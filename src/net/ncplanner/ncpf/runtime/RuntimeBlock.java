package net.ncplanner.ncpf.runtime;
import net.ncplanner.ncpf.structure.element.NcpfElement;
public class RuntimeBlock{
    public RuntimeBlock(NcpfElement block){
        this.block = block;
    }
    public final NcpfElement block;
    public NcpfElement blockRecipe;
    /** Choice indices in this block definition's property order; required for blocks declaring multipart properties. */
    public int[] multipart;
    public NcpfElement resolvePlacement(){
        return MultipartPlacement.resolve(this);
    }
}
