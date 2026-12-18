// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include "dispatch.hpp"

// Small fixed-size probe only. Keep this device independent of the game's VMA allocator.
namespace lsfg {
struct Pool { VkDevice device{}; VkPhysicalDeviceMemoryProperties memory{}; };
using VmaAllocator = Pool*;
using VmaAllocation = VkDeviceMemory;
struct VmaAllocationInfo { void* pMappedData{}; };
struct VmaAllocationCreateInfo { int usage{}, flags{}; };
constexpr int VMA_MEMORY_USAGE_GPU_ONLY=1, VMA_MEMORY_USAGE_CPU_TO_GPU=2, VMA_ALLOCATION_CREATE_MAPPED_BIT=1;

inline VkResult allocate(Pool* a, VkMemoryRequirements req, VkMemoryPropertyFlags flags, VkDeviceMemory* mem) {
    for (unsigned t=0; t<a->memory.memoryTypeCount; t++) {
        if (!(req.memoryTypeBits & (1u<<t)) || (a->memory.memoryTypes[t].propertyFlags & flags)!=flags) continue;
        VkMemoryAllocateInfo info{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO,nullptr,req.size,t};
        return vkAllocateMemory(a->device,&info,nullptr,mem);
    }
    return VK_ERROR_FEATURE_NOT_PRESENT;
}
inline VkResult vmaCreateImage(Pool* a,const VkImageCreateInfo* info,const VmaAllocationCreateInfo*,
                               VkImage* image,VkDeviceMemory* mem,void*) {
    auto r=vkCreateImage(a->device,info,nullptr,image);
    if(r!=VK_SUCCESS) return r;
    VkMemoryRequirements req{};
    vkGetImageMemoryRequirements(a->device,*image,&req);
    r=allocate(a,req,VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT,mem);
    if(r==VK_SUCCESS) {
        r=vkBindImageMemory(a->device,*image,*mem,0);
        if(r!=VK_SUCCESS) vkFreeMemory(a->device,*mem,nullptr);
    }
    if(r!=VK_SUCCESS) vkDestroyImage(a->device,*image,nullptr);
    return r;
}
inline void vmaDestroyImage(Pool* a,VkImage image,VkDeviceMemory mem) {
    vkDestroyImage(a->device,image,nullptr);
    vkFreeMemory(a->device,mem,nullptr);
}
inline VkResult vmaCreateBuffer(Pool* a,const VkBufferCreateInfo* info,const VmaAllocationCreateInfo*,
                                VkBuffer* buffer,VkDeviceMemory* mem,VmaAllocationInfo* mapped) {
    auto r=vkCreateBuffer(a->device,info,nullptr,buffer);
    if(r!=VK_SUCCESS) return r;
    VkMemoryRequirements req{};
    vkGetBufferMemoryRequirements(a->device,*buffer,&req);
    r=allocate(a,req,VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT|VK_MEMORY_PROPERTY_HOST_COHERENT_BIT,mem);
    if(r==VK_SUCCESS) {
        r=vkBindBufferMemory(a->device,*buffer,*mem,0);
        if(r==VK_SUCCESS) r=vkMapMemory(a->device,*mem,0,req.size,0,&mapped->pMappedData);
        if(r!=VK_SUCCESS) vkFreeMemory(a->device,*mem,nullptr);
    }
    if(r!=VK_SUCCESS) vkDestroyBuffer(a->device,*buffer,nullptr);
    return r;
}
inline void vmaDestroyBuffer(Pool* a,VkBuffer buffer,VkDeviceMemory mem) {
    vkUnmapMemory(a->device,mem);
    vkDestroyBuffer(a->device,buffer,nullptr);
    vkFreeMemory(a->device,mem,nullptr);
}
// Only coherent mappings are accepted.
inline void vmaFlushAllocation(Pool*,VkDeviceMemory,VkDeviceSize,VkDeviceSize) {}
}
