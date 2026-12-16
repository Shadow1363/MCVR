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
    final int eye;
    private final int bytes;
    private final VulkanHelper helper;
    private final VkDevice device;
    private final long[] buffer = new long[3];
    private final long[] memory = new long[3];
    final ByteBuffer[] mapped = new ByteBuffer[3];

    StereoBuffers(VulkanHelper helper, int size) {
        eye = size;
        bytes = eye * eye * 8;
        this.helper = helper;
        device = helper.getVulkanDevice().vkDevice();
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

    void copy(int slot, GpuTexture left, GpuTexture right) {
        var backend = helper.getVulkanDevice();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBuffer cmd = backend.createCommandEncoder().allocateAndBeginTransientCommandBuffer();
            var barrier = VkMemoryBarrier.calloc(1, stack).sType$Default()
                .srcAccessMask(VK_ACCESS_MEMORY_WRITE_BIT).dstAccessMask(VK_ACCESS_TRANSFER_READ_BIT);
            vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
                0, barrier, null, null);
            var region = VkBufferImageCopy.calloc(1, stack).bufferRowLength(eye * 2);
            region.imageSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
            region.imageExtent().set(eye, eye, 1);
            for (int i = 0; i < 2; ++i) {
                GpuTexture image = i == 0 ? left : right;
                if (image.getWidth(0) != eye || image.getHeight(0) != eye)
                    throw new IllegalStateException("Unexpected PS VR2 eye dimensions");
                region.bufferOffset((long) i * eye * 4);
                vkCmdCopyImageToBuffer(cmd, helper.getTextureHandle(image), VK_IMAGE_LAYOUT_GENERAL,
                    buffer[slot], region);
            }
            barrier.srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT).dstAccessMask(VK_ACCESS_HOST_READ_BIT);
            vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_HOST_BIT,
                0, barrier, null, null);
            check(vkEndCommandBuffer(cmd));
            backend.createCommandEncoder().execute(cmd);
            RenderSystem.getDevice().createCommandEncoder().submit();
            // Conservative first implementation. Profile before switching to per-slot fences.
            check(vkQueueWaitIdle(backend.graphicsQueue().vkQueue()));
        }
    }

    void close() {
        for (int i = 0; i < 3; ++i) {
            if (mapped[i] != null) vkUnmapMemory(device, memory[i]);
            if (buffer[i] != 0) vkDestroyBuffer(device, buffer[i], null);
            if (memory[i] != 0) vkFreeMemory(device, memory[i], null);
        }
    }
}
