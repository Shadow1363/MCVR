package org.vivecraft.client_vr.provider.psvr2;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.*;
import org.vivecraft.client_vr.render.helpers.graphics.VulkanHelper;

import java.nio.ByteBuffer;

import static org.lwjgl.vulkan.VK10.*;

/** Dedicated, coherent, side-by-side RGBA8 output buffers shared with Hmd2. */
final class StereoBuffers {
    final int width, height;
    private final int bytes, rowPixels;
    private final VulkanHelper helper;
    private final VkDevice device;
    final GpuTimings gpu;
    private final long[] buffer = new long[3];
    private final long[] memory = new long[3];
    final ByteBuffer[] mapped = new ByteBuffer[3];

    StereoBuffers(VulkanHelper helper, int width, int height) {
        this.width = width;
        this.height = height;
        // Match the linear Hmd2 texture pitch. Padding follows the right eye only.
        rowPixels = width == 2000 ? 4096 : width * 2;
        bytes = rowPixels * height * 4;
        this.helper = helper;
        device = helper.getVulkanDevice().vkDevice();
        gpu = new GpuTimings(helper.getVulkanDevice());
    }

    private static void check(int result) {
        if (result != VK_SUCCESS) throw new IllegalStateException("PS VR2 Vulkan error " + result);
    }

    void allocate() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var properties = VkPhysicalDeviceMemoryProperties.calloc(stack);
            vkGetPhysicalDeviceMemoryProperties(device.getPhysicalDevice(), properties);
            var info = VkBufferCreateInfo.calloc(stack).sType$Default().size(bytes)
                .usage(VK_BUFFER_USAGE_TRANSFER_DST_BIT).sharingMode(VK_SHARING_MODE_EXCLUSIVE);
            var req = VkMemoryRequirements.calloc(stack);
            var alloc = VkMemoryAllocateInfo.calloc(stack).sType$Default();
            var handle = stack.mallocLong(1);
            var address = stack.mallocPointer(1);
            int flags = VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
            for (int i = 0; i < 3; ++i) {
                check(vkCreateBuffer(device, info, null, handle));
                buffer[i] = handle.get(0);
                vkGetBufferMemoryRequirements(device, buffer[i], req);
                int type = -1;
                for (int t = 0; t < properties.memoryTypeCount(); ++t) {
                    int available = properties.memoryTypes(t).propertyFlags();
                    if ((req.memoryTypeBits() & (1 << t)) != 0 && (available & flags) == flags) {
                        type = t;
                        if ((available & VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT) != 0) break;
                    }
                }
                if (type < 0) throw new IllegalStateException("No coherent PS VR2 output memory");
                check(vkAllocateMemory(device, alloc.allocationSize(req.size()).memoryTypeIndex(type), null, handle));
                memory[i] = handle.get(0);
                check(vkBindBufferMemory(device, buffer[i], memory[i], 0));
                check(vkMapMemory(device, memory[i], 0, bytes, 0, address));
                mapped[i] = MemoryUtil.memByteBuffer(address.get(0), bytes);
                MemoryUtil.memSet(mapped[i], 0);
            }
        }
    }

    long recordNs, submitNs, idleNs;

    void copy(int slot, GpuTexture left, GpuTexture right, boolean batch) {
        if (slot < 0 || slot >= buffer.length || mapped[slot] == null ||
            left.getWidth(0) != width || left.getHeight(0) != height ||
            right.getWidth(0) != width || right.getHeight(0) != height)
            throw new IllegalStateException("Invalid PS VR2 stereo target");
        gpu.mark(1);
        long start = System.nanoTime();
        if (!batch) RenderSystem.getDevice().createCommandEncoder().submit();
        long recording = System.nanoTime();
        var backend = helper.getVulkanDevice();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBuffer cmd = backend.createCommandEncoder().allocateAndBeginTransientCommandBuffer();
            var barrier = VkMemoryBarrier.calloc(1, stack).sType$Default()
                .srcAccessMask(VK_ACCESS_MEMORY_WRITE_BIT).dstAccessMask(VK_ACCESS_TRANSFER_READ_BIT);
            vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
                0, barrier, null, null);
            var region = VkBufferImageCopy.calloc(1, stack).bufferRowLength(rowPixels);
            region.imageSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
            region.imageExtent().set(width, height, 1);
            for (int i = 0; i < 2; ++i) {
                GpuTexture image = i == 0 ? left : right;
                region.bufferOffset((long) i * width * 4);
                vkCmdCopyImageToBuffer(cmd, helper.getTextureHandle(image), VK_IMAGE_LAYOUT_GENERAL,
                    buffer[slot], region);
            }
            barrier.srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT).dstAccessMask(VK_ACCESS_HOST_READ_BIT);
            vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_HOST_BIT,
                0, barrier, null, null);
            check(vkEndCommandBuffer(cmd));
            // In 26.3 execute ends the shared encoder's current command buffer
            // before appending this copy. Both barriers still apply in batch mode.
            backend.createCommandEncoder().execute(cmd);
            gpu.mark(2);
            long recorded = System.nanoTime();
            RenderSystem.getDevice().createCommandEncoder().submit();
            long waiting = System.nanoTime();
            // Hmd2 must never consume a slot while the GPU is writing to it.
            check(vkQueueWaitIdle(backend.graphicsQueue().vkQueue()));
            idleNs = System.nanoTime() - waiting;
            gpu.read();
            recordNs = recorded - recording;
            submitNs = (recording - start) + (waiting - recorded);
        }
    }

    void close() {
        gpu.close();
        for (int i = 0; i < 3; ++i) {
            if (mapped[i] != null) vkUnmapMemory(device, memory[i]);
            if (buffer[i] != 0) vkDestroyBuffer(device, buffer[i], null);
            if (memory[i] != 0) vkFreeMemory(device, memory[i], null);
        }
    }
}
