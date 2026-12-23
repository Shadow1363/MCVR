// SPDX-License-Identifier: GPL-3.0-or-later
// Synthetic PE fixture adapted from PS5SX2 test_lsfg.cpp, Copyright (C) 2026 swordpdf.
#include "../probe.cpp"
#include <fstream>
#include <cassert>
#include <dlfcn.h>
using namespace lsfg;
static PFN_vkGetInstanceProcAddr load;
extern "C" PFN_vkVoidFunction vk_icdGetInstanceProcAddr(VkInstance i,const char* name){return load(i,name);}
extern "C" void pc_vr_note(const char* name,int v){std::fprintf(stderr,"%s %d\n",name,v);}
static std::vector<u8> ReadFile(const std::string& path)
{
	std::ifstream f(path, std::ios::binary);
	return std::vector<u8>((std::istreambuf_iterator<char>(f)), std::istreambuf_iterator<char>());
}

template <typename T>
static void Put(std::vector<u8>& v, size_t off, T value)
{
	if (v.size() < off + sizeof(T))
		v.resize(off + sizeof(T));
	std::memcpy(v.data() + off, &value, sizeof(T));
}

// A PE32+ DLL with one .rsrc section holding `resources` as RCDATA (type 10), one language each.
static std::vector<u8> BuildPe(const std::map<u32, std::vector<u8>>& resources, bool pe32 = false)
{
	constexpr u32 kSectionRva = 0x1000;
	constexpr u32 kSectionRaw = 0x400;
	const u16 opt_size = pe32 ? 224 : 240;
	std::vector<u8> pe(kSectionRaw, 0);
	Put<u16>(pe, 0, 0x5A4D);
	Put<u32>(pe, 0x3C, 0x40);
	Put<u32>(pe, 0x40, 0x00004550);
	const size_t coff = 0x44;
	Put<u16>(pe, coff + 0, 0x8664);
	Put<u16>(pe, coff + 2, 1); // sections
	Put<u16>(pe, coff + 16, opt_size);
	const size_t opt = coff + 20;
	Put<u16>(pe, opt, pe32 ? 0x010B : 0x020B);
	const size_t dirs = opt + (pe32 ? 96 : 112);

	// The resource tree, laid out from the section's start.
	std::vector<u8> rs;
	const u32 n = static_cast<u32>(resources.size());
	// root: 1 id entry (RCDATA)
	Put<u16>(rs, 14, 1);
	const u32 type_dir = 16 + 8;
	Put<u32>(rs, 16, 10);
	Put<u32>(rs, 20, 0x80000000u | type_dir);
	// type directory: n id entries
	Put<u16>(rs, type_dir + 14, static_cast<u16>(n));
	const u32 name_dirs = type_dir + 16 + 8 * n;
	const u32 data_entries = name_dirs + n * (16 + 8);
	u32 data_at = data_entries + n * 16;
	u32 i = 0;
	for (const auto& [id, blob] : resources)
	{
		Put<u32>(rs, type_dir + 16 + 8 * i, id);
		const u32 name_dir = name_dirs + i * 24;
		Put<u32>(rs, type_dir + 16 + 8 * i + 4, 0x80000000u | name_dir);
		Put<u16>(rs, name_dir + 14, 1);
		Put<u32>(rs, name_dir + 16, 0x409);
		const u32 data_entry = data_entries + i * 16;
		Put<u32>(rs, name_dir + 20, data_entry);
		data_at = (data_at + 3) & ~3u;
		Put<u32>(rs, data_entry, kSectionRva + data_at);
		Put<u32>(rs, data_entry + 4, static_cast<u32>(blob.size()));
		if (rs.size() < data_at + blob.size())
			rs.resize(data_at + blob.size());
		std::memcpy(rs.data() + data_at, blob.data(), blob.size());
		data_at += static_cast<u32>(blob.size());
		i++;
	}
	Put<u32>(pe, dirs + 2 * 8, kSectionRva);
	Put<u32>(pe, dirs + 2 * 8 + 4, static_cast<u32>(rs.size()));
	const size_t sec = opt + opt_size;
	std::memcpy(pe.data() + sec, ".rsrc\0\0\0", 8);
	Put<u32>(pe, sec + 8, static_cast<u32>(rs.size()));
	Put<u32>(pe, sec + 12, kSectionRva);
	Put<u32>(pe, sec + 16, static_cast<u32>(rs.size()));
	Put<u32>(pe, sec + 20, kSectionRaw);
	pe.insert(pe.end(), rs.begin(), rs.end());
	return pe;
}

static std::map<u32, std::vector<u8>> StubResources(const std::vector<u8>& stub, const std::vector<u8>& generate)
{
	std::map<u32, std::vector<u8>> res;
	for (const u32 id : PerformanceShaderIds())
		res[id + PerformanceShader::NATIVE_FP16_OFFSET] = id == PerformanceShader::GENERATE ? generate : stub;
	// What else a real DLL has (the other shader sets): ignored.
	res[1] = {1, 2, 3, 4};
	res[600] = stub;
	return res;
}

// The Binding literals of a module, in the order of its decorations.
int main(int argc,char** argv){
    assert(argc==4);
    std::string path=argv[1];
    assert(probe({},50)==-2);
    assert(probe({},40)==-11);
    assert(probe(std::vector<u8>{1,2,3},50)==-3);
    auto stub=ReadFile(path+"/stub.spv");
    auto generate=ReadFile(path+"/stub_generate.spv");
    assert(!stub.empty()&&!generate.empty());
    auto resources=StubResources(stub,generate);
    auto image=BuildPe(resources);
    void* lib=dlopen(argv[2],RTLD_NOW|RTLD_LOCAL);
    if(!lib){std::fprintf(stderr,"%s\n",dlerror());return 1;}
    load=(PFN_vkGetInstanceProcAddr)dlsym(lib,"vkGetInstanceProcAddr");
    assert(load);
    std::vector<u8> pixels(Bytes);
    draw(pixels,startX(0,2)-12,startY(0));
    assert(midpoint(pixels,0,2)&&!midpoint(pixels,1,2));
    draw(pixels,startX(0,2),startY(0));
    assert(!midpoint(pixels,0,2));
    int status=mcvr_lsfg_probe(50,image.data(),int(image.size()));
    std::fprintf(stderr,"probe returned %d\n",status);
    assert(mcvr_lsfg_start(50,image.data(),int(image.size()),1024,1)==0);
    std::vector<u8> stereo(1024*1024*8);
    for(int frame=0;frame<6;frame++){
        if(frame==3)mcvr_lsfg_reset();
        for(int y=0;y<1024;y++){
            auto row=stereo.data()+y*8192;
            std::memset(row,32+frame,4096);
            std::memset(row+4096,212+frame,4096);
        }
        auto real=stereo;
        assert(mcvr_lsfg_make(stereo.data(),1)==(frame%3==2));
        for(int y:{0,512,1023}){
            assert(stereo[y*8192+128]<50 && stereo[y*8192+4096+128]>200);
        }
        if(frame%3==2){
            std::fill(stereo.begin(),stereo.end(),0);
            mcvr_lsfg_copy(stereo.data(),1);
            assert(real==stereo);
        }
    }
    mcvr_lsfg_stop();
    assert(mcvr_lsfg_make(stereo.data(),1)<0);
    if(status==-10){ // Linear fixture exposes the exact timestamp of each dispatch.
        assert(mcvr_lsfg_start(50,image.data(),int(image.size()),1024,3)==0);
        for(int n=0;n<3;n++){
            for(int y=0;y<1024;y++){
                auto row=stereo.data()+y*8192;
                std::memset(row,n==2?160:32,4096);
                std::memset(row+4096,n==2?32:160,4096);
            }
            assert(mcvr_lsfg_make(stereo.data(),3)==(n==2?3:0));
        }
        for(int i=0;i<4;i++){
            if(i)mcvr_lsfg_copy(stereo.data(),i);
            for(int y:{0,512,1023}){
                assert(std::abs(int(stereo[y*8192+128])-(64+i*32))<=1);
                assert(std::abs(int(stereo[y*8192+4224])-(128-i*32))<=1);
            }
        }
        assert(mcvr_lsfg_make(stereo.data(),1)==1);
        mcvr_lsfg_copy(stereo.data(),1);
        assert(stereo[128]==160);
        assert(mcvr_lsfg_make(stereo.data(),3)==3);
        mcvr_lsfg_copy(stereo.data(),3);
        assert(stereo[128]==160);
        mcvr_lsfg_stop();
        assert(mcvr_lsfg_start(50,image.data(),int(image.size()),2000,3)==0);
        stereo.resize(4096*2040*4);
        for(int n=0;n<3;n++){
            for(int y=0;y<2040;y++){
                auto row=stereo.data()+y*16384;
                std::memset(row,n==2?160:32,8000);
                std::memset(row+8000,n==2?32:160,8000);
                std::memset(row+16000,77,384);
            }
            assert(mcvr_lsfg_make(stereo.data(),3)==(n==2?3:0));
        }
        for(int i=0;i<4;i++){
            if(i)mcvr_lsfg_copy(stereo.data(),i);
            for(int y:{0,1020,2039}){
                auto row=stereo.data()+y*16384;
                assert(std::abs(int(row[7996])-(64+i*32))<=1);
                assert(std::abs(int(row[8000])-(128-i*32))<=1);
                assert(row[16000]==(i==3?77:0));
            }
        }
        assert(mcvr_lsfg_make(stereo.data(),1)==1);
        mcvr_lsfg_stop();
        std::fprintf(stderr,"Full-resolution stereo, row padding and 2x fallback passed\n");
        std::fprintf(stderr,"4x stereo timestamps and real frame passed\n");
    }
    std::fprintf(stderr,"live stereo and history reset passed\n");
    return status==std::atoi(argv[3])?0:1;
}
