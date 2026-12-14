package net.ncplanner.ncpf.runtime;

import java.util.ArrayList;
import java.util.List;
import net.ncplanner.ncpf.structure.module.MultipartModule;

/** Conditional X/Y/Z arrays: omit planes/rows/cells without eligible blocks. */
public final class MultipartData{
    private MultipartData(){}
    public static MultipartModule definition(RuntimeBlock block){
        return block==null||block.block.modules==null?null:block.block.modules.getModule(MultipartModule.class);
    }
    private static List<List<List<RuntimeBlock>>> eligible(RuntimeBlock[][][] blocks){
        List<List<List<RuntimeBlock>>> planes = new ArrayList<>();
        for(var plane : blocks){
            List<List<RuntimeBlock>> rows = new ArrayList<>();
            for(var row : plane){
                List<RuntimeBlock> cells = new ArrayList<>();
                for(var block : row){
                    if(definition(block)!=null)cells.add(block);
                    else if(block!=null&&block.multipart!=null)throw new IllegalArgumentException("Multipart selections on a block without a definition");
                }
                if(!cells.isEmpty())rows.add(cells);
            }
            if(!rows.isEmpty())planes.add(rows);
        }
        return planes;
    }
    public static int[][][][] write(RuntimeBlock[][][] blocks){
        var planes = eligible(blocks);
        if(planes.isEmpty())return null;
        int[][][][] result = new int[planes.size()][][][];
        for(int x=0;x<planes.size();x++){
            var rows=planes.get(x);
            result[x]=new int[rows.size()][][];
            for(int y=0;y<rows.size();y++){
                var cells=rows.get(y);
                result[x][y]=new int[cells.size()][];
                for(int z=0;z<cells.size();z++)result[x][y][z]=definition(cells.get(z)).selections(cells.get(z).multipart);
            }
        }
        return result;
    }
    public static void read(int[][][][] data, RuntimeBlock[][][] blocks){
        var planes=eligible(blocks);
        if(data==null&&!planes.isEmpty())throw new IllegalArgumentException("Missing multipart selections");
        if(data!=null&&data.length!=planes.size())throw new IllegalArgumentException("Incorrect multipart plane count");
        List<RuntimeBlock> targets=new ArrayList<>();
        List<int[]> selections=new ArrayList<>();
        for(int x=0;x<planes.size();x++){
            var rows=planes.get(x);
            if(data!=null&&(data[x]==null||data[x].length!=rows.size()))throw new IllegalArgumentException("Incorrect multipart row count");
            for(int y=0;y<rows.size();y++){
                var cells=rows.get(y);
                if(data!=null&&(data[x][y]==null||data[x][y].length!=cells.size()))throw new IllegalArgumentException("Incorrect multipart cell count");
                for(int z=0;z<cells.size();z++){
                    if(data!=null&&data[x][y][z]==null)throw new IllegalArgumentException("Missing multipart selections");
                    targets.add(cells.get(z));
                    selections.add(definition(cells.get(z)).selections(data==null?null:data[x][y][z]));
                }
            }
        }
        for(int i=0;i<targets.size();i++)targets.get(i).multipart=selections.get(i);
    }
}
