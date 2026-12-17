import dev.vitrail.glsl.PackProgram;
import java.nio.file.Path;
import static org.lwjgl.util.shaderc.Shaderc.*;

class CheckPack {
    public static void main(String[] args) throws Exception {
        long compiler = shaderc_compiler_initialize();
        if (compiler == 0 || args.length == 0) throw new IllegalStateException();
        long options = shaderc_compile_options_initialize();
        if (options == 0) throw new IllegalStateException();
        // Simulate the resource binding and location assignment done by the game.
        shaderc_compile_options_set_auto_bind_uniforms(options, true);
        shaderc_compile_options_set_auto_map_locations(options, true);
        try {
            for (String arg : args) {
                Path file = Path.of(arg);
                ProsperoWeb.inspect(file, "shaders");
                var program = PackProgram.load(file, "final", true).orElseThrow().program();
                if (program.stages().size() != 2 || !program.sampled().contains("colortex0"))
                    throw new AssertionError(program.sampled());
                for (var stage : program.stages().values()) {
                    int kind = switch(stage.stage()) {
                        case VERTEX -> shaderc_vertex_shader;
                        case FRAGMENT -> shaderc_fragment_shader;
                        default -> throw new AssertionError(stage.stage());
                    };
                    long result = shaderc_compile_into_spv(compiler, stage.text(), kind, stage.entry(), "main", options);
                    if (result == 0) throw new IllegalStateException("No compiler result");
                    try {
                        if (shaderc_result_get_compilation_status(result) != shaderc_compilation_status_success)
                            throw new AssertionError(shaderc_result_get_error_message(result));
                        System.out.println(file.getFileName()+" "+stage.stage()+" SPIR-V bytes "+shaderc_result_get_length(result));
                    } finally { shaderc_result_release(result); }
                }
            }
        } finally { shaderc_compile_options_release(options); shaderc_compiler_release(compiler); }
    }
}
