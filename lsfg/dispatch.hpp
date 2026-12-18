// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
extern "C" PFN_vkVoidFunction vk_icdGetInstanceProcAddr(VkInstance,const char*);
// These entry points are private to the serialized launcher test, separate from the UI device.
namespace lsfg {
inline PFN_vkDestroyInstance vkDestroyInstance{};
inline PFN_vkEnumeratePhysicalDevices vkEnumeratePhysicalDevices{};
inline PFN_vkGetPhysicalDeviceFeatures2 vkGetPhysicalDeviceFeatures2{};
inline PFN_vkGetPhysicalDeviceFormatProperties vkGetPhysicalDeviceFormatProperties{};
inline PFN_vkGetPhysicalDeviceMemoryProperties vkGetPhysicalDeviceMemoryProperties{};
inline PFN_vkGetPhysicalDeviceProperties vkGetPhysicalDeviceProperties{};
inline PFN_vkGetPhysicalDeviceQueueFamilyProperties vkGetPhysicalDeviceQueueFamilyProperties{};
inline PFN_vkCreateDevice vkCreateDevice{};
inline PFN_vkGetDeviceProcAddr vkGetDeviceProcAddr{};
inline PFN_vkEnumerateDeviceExtensionProperties vkEnumerateDeviceExtensionProperties{};
inline PFN_vkAllocateCommandBuffers vkAllocateCommandBuffers{};
inline PFN_vkAllocateDescriptorSets vkAllocateDescriptorSets{};
inline PFN_vkAllocateMemory vkAllocateMemory{};
inline PFN_vkBeginCommandBuffer vkBeginCommandBuffer{};
inline PFN_vkBindBufferMemory vkBindBufferMemory{};
inline PFN_vkBindImageMemory vkBindImageMemory{};
inline PFN_vkCmdBindDescriptorSets vkCmdBindDescriptorSets{};
inline PFN_vkCmdBindPipeline vkCmdBindPipeline{};
inline PFN_vkCmdClearColorImage vkCmdClearColorImage{};
inline PFN_vkCmdCopyBufferToImage vkCmdCopyBufferToImage{};
inline PFN_vkCmdCopyImageToBuffer vkCmdCopyImageToBuffer{};
inline PFN_vkCmdDispatch vkCmdDispatch{};
inline PFN_vkCmdPipelineBarrier vkCmdPipelineBarrier{};
inline PFN_vkCreateBuffer vkCreateBuffer{};
inline PFN_vkCreateCommandPool vkCreateCommandPool{};
inline PFN_vkCreateComputePipelines vkCreateComputePipelines{};
inline PFN_vkCreateDescriptorPool vkCreateDescriptorPool{};
inline PFN_vkCreateDescriptorSetLayout vkCreateDescriptorSetLayout{};
inline PFN_vkCreateImage vkCreateImage{};
inline PFN_vkCreateImageView vkCreateImageView{};
inline PFN_vkCreatePipelineLayout vkCreatePipelineLayout{};
inline PFN_vkCreateSampler vkCreateSampler{};
inline PFN_vkCreateShaderModule vkCreateShaderModule{};
inline PFN_vkDestroyBuffer vkDestroyBuffer{};
inline PFN_vkDestroyCommandPool vkDestroyCommandPool{};
inline PFN_vkDestroyDescriptorPool vkDestroyDescriptorPool{};
inline PFN_vkDestroyDescriptorSetLayout vkDestroyDescriptorSetLayout{};
inline PFN_vkDestroyDevice vkDestroyDevice{};
inline PFN_vkDestroyImage vkDestroyImage{};
inline PFN_vkDestroyImageView vkDestroyImageView{};
inline PFN_vkDestroyPipeline vkDestroyPipeline{};
inline PFN_vkDestroyPipelineLayout vkDestroyPipelineLayout{};
inline PFN_vkDestroySampler vkDestroySampler{};
inline PFN_vkDestroyShaderModule vkDestroyShaderModule{};
inline PFN_vkEndCommandBuffer vkEndCommandBuffer{};
inline PFN_vkFreeMemory vkFreeMemory{};
inline PFN_vkGetBufferMemoryRequirements vkGetBufferMemoryRequirements{};
inline PFN_vkGetDeviceQueue vkGetDeviceQueue{};
inline PFN_vkGetImageMemoryRequirements vkGetImageMemoryRequirements{};
inline PFN_vkMapMemory vkMapMemory{};
inline PFN_vkQueueSubmit vkQueueSubmit{};
inline PFN_vkQueueWaitIdle vkQueueWaitIdle{};
inline PFN_vkResetCommandBuffer vkResetCommandBuffer{};
inline PFN_vkUnmapMemory vkUnmapMemory{};
inline PFN_vkUpdateDescriptorSets vkUpdateDescriptorSets{};

inline bool instanceDispatch(VkInstance instance) {
#define GET(name) if (!(vk##name = reinterpret_cast<PFN_vk##name>(vk_icdGetInstanceProcAddr(instance, "vk" #name)))) return false
    GET(DestroyInstance);
    GET(EnumeratePhysicalDevices);
    GET(GetPhysicalDeviceFeatures2);
    GET(GetPhysicalDeviceFormatProperties);
    GET(GetPhysicalDeviceMemoryProperties);
    GET(GetPhysicalDeviceProperties);
    GET(GetPhysicalDeviceQueueFamilyProperties);
    GET(CreateDevice);
    GET(GetDeviceProcAddr);
    GET(EnumerateDeviceExtensionProperties);
#undef GET
    return true;
}
inline bool deviceDispatch(VkDevice device) {
#define GET(name) if (!(vk##name = reinterpret_cast<PFN_vk##name>(vkGetDeviceProcAddr(device, "vk" #name)))) return false
    GET(AllocateCommandBuffers);
    GET(AllocateDescriptorSets);
    GET(AllocateMemory);
    GET(BeginCommandBuffer);
    GET(BindBufferMemory);
    GET(BindImageMemory);
    GET(CmdBindDescriptorSets);
    GET(CmdBindPipeline);
    GET(CmdClearColorImage);
    GET(CmdCopyBufferToImage);
    GET(CmdCopyImageToBuffer);
    GET(CmdDispatch);
    GET(CmdPipelineBarrier);
    GET(CreateBuffer);
    GET(CreateCommandPool);
    GET(CreateComputePipelines);
    GET(CreateDescriptorPool);
    GET(CreateDescriptorSetLayout);
    GET(CreateImage);
    GET(CreateImageView);
    GET(CreatePipelineLayout);
    GET(CreateSampler);
    GET(CreateShaderModule);
    GET(DestroyBuffer);
    GET(DestroyCommandPool);
    GET(DestroyDescriptorPool);
    GET(DestroyDescriptorSetLayout);
    GET(DestroyDevice);
    GET(DestroyImage);
    GET(DestroyImageView);
    GET(DestroyPipeline);
    GET(DestroyPipelineLayout);
    GET(DestroySampler);
    GET(DestroyShaderModule);
    GET(EndCommandBuffer);
    GET(FreeMemory);
    GET(GetBufferMemoryRequirements);
    GET(GetDeviceQueue);
    GET(GetImageMemoryRequirements);
    GET(MapMemory);
    GET(QueueSubmit);
    GET(QueueWaitIdle);
    GET(ResetCommandBuffer);
    GET(UnmapMemory);
    GET(UpdateDescriptorSets);
#undef GET
    return true;
}
}
