package org.vivecraft.client_vr.provider.psvr2;

import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import static org.lwjgl.vulkan.VK10.*;

/** Sparse GPU timeline markers. Read only after the existing eye-copy queue wait. */
final class GpuTimings {
    private final VulkanDevice device;
    private GpuQueryPool pool;
    private int bits, index;
    private double period;
    private boolean armed, disabled;
    private long renderUs = -1, copyUs;

    GpuTimings(VulkanDevice device) { this.device = device; }

    private boolean create() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var physical = device.vkDevice().getPhysicalDevice();
            var count = stack.ints(0);
            vkGetPhysicalDeviceQueueFamilyProperties(physical, count, null);
            int family = device.graphicsQueue().queueFamilyIndex();
            if (family < 0 || family >= count.get(0)) return false;
            var props = VkQueueFamilyProperties.calloc(count.get(0), stack);
            vkGetPhysicalDeviceQueueFamilyProperties(physical, count, props);
            bits = props.get(family).timestampValidBits();
            if (bits < 36 || bits > 64) return false;
            var info = VkPhysicalDeviceProperties.calloc(stack);
            vkGetPhysicalDeviceProperties(physical, info);
            period = info.limits().timestampPeriod();
            if (!(period > 0 && Double.isFinite(period))) return false;
            pool = device.createTimestampQueryPool(3);
            return pool != null;
        }
    }

    void start(boolean enabled) {
        renderUs = -1;
        // A skipped endFrame may leave a marker in the encoder. Never reset it in flight.
        if (armed) { disable(); return; }
        if (!enabled || disabled || index++ % 5 != 0) return;
        try {
            if (pool == null && !create()) { disable(); return; }
            device.createCommandEncoder().writeTimestamp(pool, 0);
            armed = true;
        } catch (RuntimeException | LinkageError unavailable) { disable(); }
    }

    void mark(int point) {
        if (!armed) return;
        try { device.createCommandEncoder().writeTimestamp(pool, point); }
        catch (RuntimeException | LinkageError unavailable) { disable(); }
    }

    void read() {
        if (!armed) return;
        armed = false;
        try {
            var ticks = pool.getValues(0, 3);
            if (ticks[0].isEmpty() || ticks[1].isEmpty() || ticks[2].isEmpty()) return;
            long mid = ticks[1].getAsLong();
            long render = FrameStats.elapsedUs(ticks[0].getAsLong(), mid, bits, period);
            long copy = FrameStats.elapsedUs(mid, ticks[2].getAsLong(), bits, period);
            if (render > 0 && copy >= 0) { renderUs = render; copyUs = copy; }
        } catch (RuntimeException | LinkageError unavailable) { disable(); }
    }

    void collect(FrameStats stats) {
        if (renderUs > 0) stats.gpu(renderUs, copyUs);
        renderUs = -1;
    }

    private void disable() { disabled = true; armed = false; }
    void close() { if (pool != null) pool.close(); }
}
