package net.ncplanner.ncpf.structure.module;
import java.util.Set;
import net.ncplanner.ncpf.registry.NcpfRegistered;
import net.ncplanner.ncpf.structure.NcpfElementStack;
@NcpfRegistered("ncpf:recipe_processing")
public class RecipeProcessingModule implements NcpfModule{
    public Set<NcpfElementStack> inputs;
    public Set<NcpfElementStack> outputs;
    public Float time;
    public Float power;
}
