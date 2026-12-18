import java.nio.file.*;
import static org.lwjgl.util.shaderc.Shaderc.*;
class CompileStub {
 public static void main(String[] args)throws Exception{
 long c=shaderc_compiler_initialize(), o=shaderc_compile_options_initialize();
 shaderc_compile_options_set_target_env(o,shaderc_target_env_vulkan,shaderc_env_version_vulkan_1_1);
 for(String s:new String[]{"stub","stub_generate"}){
 long r=shaderc_compile_into_spv(c,Files.readString(Path.of(args[0],s+".comp")),shaderc_compute_shader,s,"main",o);
 if(shaderc_result_get_compilation_status(r)!=0)throw new Exception(shaderc_result_get_error_message(r));
 var buf=shaderc_result_get_bytes(r); byte[] b=new byte[buf.remaining()];buf.get(b);Files.write(Path.of(args[1],s+".spv"),b);shaderc_result_release(r);
 }
 shaderc_compile_options_release(o);shaderc_compiler_release(c);
 }
}
