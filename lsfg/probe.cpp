// SPDX-License-Identifier: GPL-3.0-or-later
// MCVR 2026. Stereo experiment adapted from Swordpdf's PS5SX2 test_lsfg.cpp
// Copyright (C) 2026 swordpdf. See README.md for revisions and attribution.
#include "ps5sx2/lsfg_backend.h"
#include "ps5sx2/lsfg_translate.h"
#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <sys/stat.h>

extern "C" void pc_vr_note(const char*,int);
namespace lsfg {
namespace {
constexpr int W=640,H=360,Side=48,Step=24;
constexpr int Bytes=W*H*4;
struct Context {
    VkInstance instance{};
    VkPhysicalDevice physical{};
    Pool pool{};
    VkCommandPool commands{};
    VkQueue queue{};
    VkCommandBuffer cmd{};
    ~Context() {
        if(commands) vkDestroyCommandPool(pool.device,commands,nullptr);
        if(pool.device && vkDestroyDevice) vkDestroyDevice(pool.device,nullptr);
        if(instance && vkDestroyInstance) vkDestroyInstance(instance,nullptr);
    }
    bool open(const ShaderModules& modules) {
        auto create=reinterpret_cast<PFN_vkCreateInstance>(vk_icdGetInstanceProcAddr(nullptr,"vkCreateInstance"));
        VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO};
        app.apiVersion=VK_API_VERSION_1_1;
        app.pApplicationName="MCVR stereo probe";
        VkInstanceCreateInfo ci{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO};
        ci.pApplicationInfo=&app;
        if(!create || create(&ci,nullptr,&instance)!=VK_SUCCESS || !instanceDispatch(instance)) return false;
        u32 n=1;
        if(vkEnumeratePhysicalDevices(instance,&n,&physical)<0 || !n) return false;
        VkPhysicalDeviceProperties props{};
        vkGetPhysicalDeviceProperties(physical,&props);
        pc_vr_note("lsfg.api",props.apiVersion);
        if(props.apiVersion<VK_API_VERSION_1_1) return false;
        vkGetPhysicalDeviceMemoryProperties(physical,&pool.memory);
        vkGetPhysicalDeviceQueueFamilyProperties(physical,&n,nullptr);
        std::vector<VkQueueFamilyProperties> families(n);
        vkGetPhysicalDeviceQueueFamilyProperties(physical,&n,families.data());
        u32 index=0;
        while(index<n && (!families[index].queueCount || !(families[index].queueFlags&VK_QUEUE_COMPUTE_BIT))) ++index;
        if(index==n) return false;
        VkPhysicalDeviceShaderFloat16Int8Features fp{VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES};
        VkPhysicalDeviceVulkanMemoryModelFeatures mm{VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_MEMORY_MODEL_FEATURES};
        VkPhysicalDeviceFeatures2 features{VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2};
        bool need[5347]{};
        for(const auto& entry:modules) {
            auto info=DescribeSpirv(entry.second);
            if(!info.valid || info.entry_point!="main") return false;
            for(auto cap:info.capabilities) if(cap<5347) need[cap]=true;
        }
        if(vkEnumerateDeviceExtensionProperties(physical,nullptr,&n,nullptr)!=VK_SUCCESS) return false;
        std::vector<VkExtensionProperties> exts(n);
        if(vkEnumerateDeviceExtensionProperties(physical,nullptr,&n,exts.data())!=VK_SUCCESS) return false;
        std::vector<const char*> enabled;
        auto add=[&](const char* name){
            for(const auto& ext:exts) if(!std::strcmp(name,ext.extensionName)){enabled.push_back(name);return true;}
            return false;
        };
        const bool fpNeeded=need[9]||need[39], mmNeeded=need[5345]||need[5346];
        if(fpNeeded && add(VK_KHR_SHADER_FLOAT16_INT8_EXTENSION_NAME)) features.pNext=&fp;
        if(mmNeeded && add(VK_KHR_VULKAN_MEMORY_MODEL_EXTENSION_NAME)){mm.pNext=features.pNext;features.pNext=&mm;}
        vkGetPhysicalDeviceFeatures2(physical,&features);
        const auto& a=features.features;
        const int missing=(need[9]&&!fp.shaderFloat16) | ((need[39]&&!fp.shaderInt8)<<1) |
            ((need[22]&&!a.shaderInt16)<<2) | ((need[49]&&!a.shaderStorageImageExtendedFormats)<<3) |
            ((need[55]&&!a.shaderStorageImageReadWithoutFormat)<<4) |
            ((need[56]&&!a.shaderStorageImageWriteWithoutFormat)<<5) |
            ((mmNeeded&&!mm.vulkanMemoryModel)<<6) | ((need[5346]&&!mm.vulkanMemoryModelDeviceScope)<<7);
        pc_vr_note("lsfg.missing",missing);
        if(missing) return false;
        features.features={};
        features.features.shaderInt16=need[22];
        features.features.shaderStorageImageExtendedFormats=need[49];
        features.features.shaderStorageImageReadWithoutFormat=need[55];
        features.features.shaderStorageImageWriteWithoutFormat=need[56];
        fp.shaderFloat16=need[9];fp.shaderInt8=need[39];
        float priority=1;
        VkDeviceQueueCreateInfo q{VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO};
        q.queueFamilyIndex=index;q.queueCount=1;q.pQueuePriorities=&priority;
        VkDeviceCreateInfo di{VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO};
        di.pNext=&features;di.queueCreateInfoCount=1;di.pQueueCreateInfos=&q;
        di.enabledExtensionCount=enabled.size();di.ppEnabledExtensionNames=enabled.data();
        if(vkCreateDevice(physical,&di,nullptr,&pool.device)!=VK_SUCCESS || !deviceDispatch(pool.device)) return false;
        vkGetDeviceQueue(pool.device,index,0,&queue);
        VkCommandPoolCreateInfo pi{VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO};
        pi.flags=VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;pi.queueFamilyIndex=index;
        if(vkCreateCommandPool(pool.device,&pi,nullptr,&commands)!=VK_SUCCESS) return false;
        VkCommandBufferAllocateInfo ai{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO,nullptr,commands,VK_COMMAND_BUFFER_LEVEL_PRIMARY,1};
        return vkAllocateCommandBuffers(pool.device,&ai,&cmd)==VK_SUCCESS;
    }
};

void barrier(VkCommandBuffer cmd,VkImage image,VkImageLayout old,VkAccessFlags src,VkAccessFlags dst) {
    VkImageMemoryBarrier b{VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER};
    b.image=image;b.oldLayout=old;b.newLayout=VK_IMAGE_LAYOUT_GENERAL;
    b.srcAccessMask=src;b.dstAccessMask=dst;
    b.srcQueueFamilyIndex=b.dstQueueFamilyIndex=VK_QUEUE_FAMILY_IGNORED;
    b.subresourceRange={VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};
    vkCmdPipelineBarrier(cmd,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,0,0,nullptr,0,nullptr,1,&b);
}
constexpr int startX(int eye,int frame){return (eye?368:160)+Step*frame;}
constexpr int startY(int eye){return eye?202:110;}
void draw(std::span<u8> pixels,int left,int top) {
    for(int y=0;y<H;y++)for(int x=0;x<W;x++){
        auto p=pixels.data()+4*(W*y+x);
        p[0]=p[1]=p[2]=(x>=left&&x<left+Side&&y>=top&&y<top+Side)?240:64;
        p[3]=255;
    }
}
bool midpoint(std::span<const u8> pixels,int eye,int frame){
    int x0=startX(eye,frame)-Step/2,y0=startY(eye);
    int bright=0,matched=0;
    double sx=0,sy=0;
    for(int y=0;y<H;y++)for(int x=0;x<W;x++){
        auto p=pixels.data()+4*(W*y+x);
        if(p[0]+p[1]+p[2]<=3*160) continue;
        bright++;sx+=x;sy+=y;
        if(x>=x0&&x<x0+Side&&y>=y0&&y<y0+Side) matched++;
    }
    // A copy of either input or a simple 50/50 dissolve must not pass.
    return matched>Side*Side*0.8 && bright<Side*Side*1.3 &&
        std::abs(sx/bright-(x0+Side/2-0.5))<=4 && std::abs(sy/bright-(y0+Side/2-0.5))<=3;
}
int run(const ShaderModules& modules, int percent) {
    Context gpu;
    if(!gpu.open(modules)) return -6;
    Device d{gpu.physical,gpu.pool.device,&gpu.pool,{}};
    Backend fg[2];
    Buffer up[2],down[2];
    for(int eye=0;eye<2;eye++){
        std::string error;
        if(!fg[eye].Create(d.physical,d.device,d.allocator,modules,W,H,VK_FORMAT_R8G8B8A8_UNORM,percent/100.f,error)){
            std::fprintf(stderr,"MCVR LSFG pipeline: %s\n",error.c_str());
            return -7;
        }
        up[eye]=CreateUploadBuffer(d,Bytes,VK_BUFFER_USAGE_TRANSFER_SRC_BIT);
        down[eye]=CreateUploadBuffer(d,Bytes,VK_BUFFER_USAGE_TRANSFER_DST_BIT);
        if(!d.Ok())return -8;
    }
    pc_vr_note("lsfg.chains",2);
    const auto cmd=gpu.cmd;
    VkBufferImageCopy region{};
    region.imageSubresource={VK_IMAGE_ASPECT_COLOR_BIT,0,0,1};region.imageExtent={W,H,1};
    int passed=0;
    for(int n=0;n<6;n++){
        VkCommandBufferBeginInfo begin{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};
        begin.flags=VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
        if(vkResetCommandBuffer(cmd,0)!=VK_SUCCESS || vkBeginCommandBuffer(cmd,&begin)!=VK_SUCCESS)return -9;
        int made=0;
        for(int eye=0;eye<2;eye++){
            draw(up[eye].Mapped(),startX(eye,n),startY(eye));
            up[eye].Flush();
            const auto input=fg[eye].FrameImage();
            barrier(cmd,input,VK_IMAGE_LAYOUT_UNDEFINED,0,VK_ACCESS_TRANSFER_WRITE_BIT);
            vkCmdCopyBufferToImage(cmd,*up[eye],input,VK_IMAGE_LAYOUT_GENERAL,1,&region);
            barrier(cmd,input,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_TRANSFER_WRITE_BIT,VK_ACCESS_SHADER_READ_BIT);
            if(fg[eye].Record(cmd)){
                made|=1<<eye;
                auto output=fg[eye].OutputImage();
                barrier(cmd,output,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_SHADER_WRITE_BIT,VK_ACCESS_TRANSFER_READ_BIT);
                vkCmdCopyImageToBuffer(cmd,output,VK_IMAGE_LAYOUT_GENERAL,*down[eye],1,&region);
                barrier(cmd,output,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_TRANSFER_READ_BIT,VK_ACCESS_SHADER_WRITE_BIT);
            }
        }
        if(vkEndCommandBuffer(cmd)!=VK_SUCCESS || made!=(n>=2?3:0))return -9;
        VkSubmitInfo submit{VK_STRUCTURE_TYPE_SUBMIT_INFO};
        submit.commandBufferCount=1;submit.pCommandBuffers=&cmd;
        auto start=std::chrono::steady_clock::now();
        if(vkQueueSubmit(gpu.queue,1,&submit,VK_NULL_HANDLE)!=VK_SUCCESS || vkQueueWaitIdle(gpu.queue)!=VK_SUCCESS)return -9;
        if(made){
            pc_vr_note("lsfg.pair.us",std::chrono::duration_cast<std::chrono::microseconds>(std::chrono::steady_clock::now()-start).count());
            int mask=0;
            for(int eye=0;eye<2;eye++)if(midpoint(down[eye].Mapped(),eye,n))mask|=1<<eye;
            pc_vr_note("lsfg.midpoint.eyes",mask);
            if(mask==3)passed++;
        }
    }
    pc_vr_note("lsfg.passed",passed);
    return passed==4?0:-10;
}
int probe(std::span<const u8> image,int percent){
    if(percent!=50&&percent!=75&&percent!=100)return -11;
    if(image.empty()||image.size()>512ull*1024*1024)return -2;
    ShaderModules modules;
    auto status=ParseShaderModules(image,modules);
    pc_vr_note("lsfg.modules",modules.size());
    if(status!=LosslessStatus::Ok)return -int(status);
    if(modules.size()!=25)return -4;
    return run(modules,percent);
}
}
}
extern "C" int mcvr_lsfg_probe(int percent,const unsigned char* bytes,int size) {
    pc_vr_note("lsfg.flow",percent);
    pc_vr_note("lsfg.bytes",size);
    int status=lsfg::probe({bytes,static_cast<size_t>(size)},percent);
    pc_vr_note("lsfg.result",status);
    return status;
}

// One live pair, serialized by ClientStartup25.psvr2. The upload stays intact
// until the real frame has been copied into the next acquired display slot.
namespace lsfg {
struct LivePair {
    Context gpu;
    Backend fg[2];
    Buffer up,down[3];
    unsigned side, height, pitch, bytes, generations, capacity;
    unsigned warm = 0;

    int open(const ShaderModules& modules,int percent,unsigned eye,unsigned count) {
        capacity=generations=count;
        side=eye;
        // Both eye images are packed before the trailing Hmd2 row padding.
        height=side==2000 ? 2040 : side;
        pitch=side==2000 ? 4096 : side*2;
        bytes=pitch*height*4;
        pc_vr_note("lsfg.live.pitch",pitch);
        pc_vr_note("lsfg.live.height",height);
        if(!gpu.open(modules)) return -6;
        Device d{gpu.physical,gpu.pool.device,&gpu.pool,{}};
        for(auto& chain:fg) {
            std::string error;
            if(!chain.Create(d.physical,d.device,d.allocator,modules,side,height,
                             VK_FORMAT_R8G8B8A8_UNORM,percent/100.f,error)) return -7;
        }
        up=CreateUploadBuffer(d,bytes,VK_BUFFER_USAGE_TRANSFER_SRC_BIT);
        if(!d.Ok() || up.Mapped().size()!=bytes)return -8;
        for(unsigned i=0;i<generations;i++){
            down[i]=CreateUploadBuffer(d,bytes,VK_BUFFER_USAGE_TRANSFER_DST_BIT);
            if(!d.Ok() || down[i].Mapped().size()!=bytes)return -8;
            if(pitch!=2*side) {
                std::memset(down[i].Mapped().data(),0,bytes);
                down[i].Flush();
            }
        }
        return 0;
    }

    int process(void* stereo) {
        const auto cmd=gpu.cmd;
        VkCommandBufferBeginInfo begin{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};
        begin.flags=VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
        if(vkResetCommandBuffer(cmd,0)!=VK_SUCCESS || vkBeginCommandBuffer(cmd,&begin)!=VK_SUCCESS)return -9;
        std::memcpy(up.Mapped().data(),stereo,bytes);
        up.Flush();
        VkBufferImageCopy region{};
        region.bufferRowLength=pitch;
        region.imageExtent={side,height,1};
        region.imageSubresource={VK_IMAGE_ASPECT_COLOR_BIT,0,0,1};
        int made=0;
        for(unsigned eye=0;eye<2;eye++) {
            region.bufferOffset=eye*side*4;
            auto input=fg[eye].FrameImage();
            barrier(cmd,input,VK_IMAGE_LAYOUT_UNDEFINED,0,VK_ACCESS_TRANSFER_WRITE_BIT);
            vkCmdCopyBufferToImage(cmd,*up,input,VK_IMAGE_LAYOUT_GENERAL,1,&region);
            barrier(cmd,input,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_TRANSFER_WRITE_BIT,VK_ACCESS_SHADER_READ_BIT);
            if(fg[eye].Record(cmd,generations)) {
                ++made;
                auto output=fg[eye].OutputImage();
                for(unsigned i=0;i<generations;i++){
                    if(i)fg[eye].Generate(cmd,generations,i);
                    barrier(cmd,output,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_SHADER_WRITE_BIT,VK_ACCESS_TRANSFER_READ_BIT);
                    vkCmdCopyImageToBuffer(cmd,output,VK_IMAGE_LAYOUT_GENERAL,*down[i],1,&region);
                    barrier(cmd,output,VK_IMAGE_LAYOUT_GENERAL,VK_ACCESS_TRANSFER_READ_BIT,VK_ACCESS_SHADER_WRITE_BIT);
                }
            }
        }
        if(vkEndCommandBuffer(cmd)!=VK_SUCCESS || made!=(warm<2?0:2))return -9;
        VkSubmitInfo submit{VK_STRUCTURE_TYPE_SUBMIT_INFO};
        submit.commandBufferCount=1;
        submit.pCommandBuffers=&cmd;
        if(vkQueueSubmit(gpu.queue,1,&submit,VK_NULL_HANDLE)!=VK_SUCCESS ||
           vkQueueWaitIdle(gpu.queue)!=VK_SUCCESS)return -9;
        if(!made){++warm;return 0;}
        std::memcpy(stereo,down[0].Mapped().data(),bytes);
        return generations;
    }
};
static LivePair* live;
}
extern "C" void mcvr_lsfg_stop() {
    delete lsfg::live;
    lsfg::live=nullptr;
}
extern "C" int mcvr_lsfg_start(int percent,const unsigned char* bytes,int size,unsigned side,unsigned count) {
    using namespace lsfg;
    mcvr_lsfg_stop();
    if((count!=1 && count!=3) || !bytes || size<=0 || size>512*1024*1024 || percent!=50 ||
       (side!=1024 && side!=1280 && side!=1440 && side!=1600 && side!=2000)) return -11;
    ShaderModules modules;
    auto parsed=ParseShaderModules({bytes,static_cast<size_t>(size)},modules);
    pc_vr_note("lsfg.live.modules",modules.size());
    if(parsed!=LosslessStatus::Ok)return -int(parsed);
    if(modules.size()!=25)return -4;
    auto pair=std::make_unique<LivePair>();
    int rc=pair->open(modules,percent,side,count);
    if(!rc)live=pair.release();
    return rc;
}
extern "C" void mcvr_lsfg_reset() {
    if(auto pair=lsfg::live) {
        pair->warm=0;
        for(auto& chain:pair->fg)chain.Reset();
    }
}
extern "C" int mcvr_lsfg_make(void* stereo,unsigned count) {
    auto pair=lsfg::live;
    if(!pair || (count!=1 && count!=3) || count>pair->capacity)return -11;
    pair->generations=count;
    return pair->process(stereo);
}
// Index equal to the generation count selects the original input.
extern "C" void mcvr_lsfg_copy(void* stereo,unsigned index) {
    auto pair=lsfg::live;
    auto pixels=index<pair->generations ? pair->down[index].Mapped() : pair->up.Mapped();
    std::memcpy(stereo,pixels.data(),pixels.size());
}
