package net.ncplanner.ncpf.runtime;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import net.ncplanner.ncpf.io.NcpfJsonConverter;
import net.ncplanner.ncpf.structure.BlockstateMap;
import net.ncplanner.ncpf.structure.element.BlockElement;
import net.ncplanner.ncpf.structure.element.LegacyBlockElement;
import net.ncplanner.ncpf.structure.element.NcpfElement;

/** Resolves selections into a detached block element for a game importer. */
public final class MultipartPlacement{
    private MultipartPlacement(){}
    public static NcpfElement resolve(RuntimeBlock block){
        var definition=MultipartData.definition(block);
        if(block==null)throw new IllegalArgumentException("Missing placement block");
        if(definition==null&&block.multipart!=null)throw new IllegalArgumentException("Selections without a multipart definition");
        NcpfElement result=NcpfJsonConverter.gson.fromJson(NcpfJsonConverter.gson.toJsonTree(block.block, NcpfElement.class), NcpfElement.class);
        if(definition==null)return result;
        int[] selected=definition.selections(block.multipart);
        BlockstateMap states;
        String nbt;
        if(result instanceof BlockElement b){states=b.blockstate;nbt=b.nbt;}
        else if(result instanceof LegacyBlockElement b){states=b.blockstate;nbt=b.nbt;}
        else throw new IllegalArgumentException("Multipart placement requires a concrete block or legacy_block element");
        JsonObject stateObject=states==null?new JsonObject():NcpfJsonConverter.gson.toJsonTree(states).getAsJsonObject();
        Map<String, byte[]> arrays=new LinkedHashMap<>();
        for(var p : definition.properties)if(p.mapping.type.equals("nbt_byte_array"))arrays.compute(p.mapping.key, (key, old) -> old==null?new byte[p.mapping.index+1]:java.util.Arrays.copyOf(old, Math.max(old.length,p.mapping.index+1)));
        for(int i=0;i<selected.length;i++){
            var p=definition.properties[i];
            Object value=p.values[selected[i]].value;
            if(p.mapping.type.equals("blockstate"))stateObject.add(p.mapping.key,NcpfJsonConverter.gson.toJsonTree(value instanceof Number?net.ncplanner.ncpf.structure.module.MultipartModule.integerValue(value):value));
            else arrays.get(p.mapping.key)[p.mapping.index]=net.ncplanner.ncpf.structure.module.MultipartModule.byteValue(value);
        }
        if(!arrays.isEmpty()){
            Map<String,String> fields=compound(nbt);
            for(var entry : arrays.entrySet()){
                StringBuilder value=new StringBuilder("[B;");
                for(int i=0;i<entry.getValue().length;i++){
                    if(i>0)value.append(',');
                    value.append(entry.getValue()[i]).append('b');
                }
                fields.put(entry.getKey(),value.append(']').toString());
            }
            StringBuilder text=new StringBuilder("{");
            for(var entry : fields.entrySet()){
                if(text.length()>1)text.append(',');
                text.append(quoteKey(entry.getKey())).append(':').append(entry.getValue());
            }
            nbt=text.append('}').toString();
        }
        BlockstateMap resolvedStates=stateObject.isEmpty()?states:NcpfJsonConverter.gson.fromJson(stateObject,BlockstateMap.class);
        if(result instanceof BlockElement b){b.blockstate=resolvedStates;b.nbt=nbt;}
        else if(result instanceof LegacyBlockElement b){b.blockstate=resolvedStates;b.nbt=nbt;}
        return result;
    }
    private static String quoteKey(String key){
        return '"'+key.replace("\\", "\\\\").replace("\"", "\\\"")+'"';
    }
    // Only split the root compound; nested SNBT is retained verbatim, including typed arrays.
    private static Map<String,String> compound(String snbt){
        Map<String,String> fields=new LinkedHashMap<>();
        if(snbt==null||snbt.isBlank())return fields;
        String text=snbt.trim();
        if(!text.startsWith("{")||!text.endsWith("}"))throw new IllegalArgumentException("Base NBT must be an SNBT compound");
        int start=1,colon=-1;
        StringBuilder nesting=new StringBuilder();
        char quote=0;
        boolean escape=false;
        for(int i=1;i<text.length();i++){
            char c=text.charAt(i);
            if(quote!=0){
                if(escape)escape=false;
                else if(c=='\\')escape=true;
                else if(c==quote)quote=0;
                continue;
            }
            if(c=='\''||c=='"'){quote=c;continue;}
            if(c=='{'||c=='['){nesting.append(c);continue;}
            if(c=='}'||c==']'){
                if(nesting.length()>0){
                    char open=nesting.charAt(nesting.length()-1);
                    if((c=='}'&&open!='{')||(c==']'&&open!='['))throw new IllegalArgumentException("Unbalanced SNBT");
                    nesting.setLength(nesting.length()-1);
                    continue;
                }
                if(c!= '}'||i!=text.length()-1)throw new IllegalArgumentException("Unbalanced SNBT");
            }
            if(nesting.length()==0&&c==':'&&colon<0)colon=i;
            if(nesting.length()==0&&(c==','||i==text.length()-1)){
                String entry=text.substring(start,i).trim();
                if(!entry.isEmpty()){
                    if(colon<start)throw new IllegalArgumentException("Missing SNBT field value");
                    String key=key(text.substring(start,colon).trim());
                    String value=text.substring(colon+1,i).trim();
                    if(value.isEmpty()||fields.putIfAbsent(key,value)!=null)throw new IllegalArgumentException("Empty or duplicate SNBT field: "+key);
                }else if(i!=text.length()-1)throw new IllegalArgumentException("Empty SNBT field");
                start=i+1;colon=-1;
            }
        }
        if(quote!=0||nesting.length()!=0||start!=text.length())throw new IllegalArgumentException("Unterminated SNBT");
        return fields;
    }
    private static String key(String key){
        if(key.isEmpty())throw new IllegalArgumentException("Missing SNBT key");
        char quote=key.charAt(0);
        if(quote!='\''&&quote!='"'){
            if(!key.matches("[A-Za-z0-9._+\\-]+"))throw new IllegalArgumentException("Invalid SNBT key");
            return key;
        }
        if(key.length()<2||key.charAt(key.length()-1)!=quote)throw new IllegalArgumentException("Invalid quoted SNBT key");
        StringBuilder result=new StringBuilder();
        for(int i=1;i<key.length()-1;i++){
            char c=key.charAt(i);
            if(c=='\\'){
                if(++i>=key.length()-1)throw new IllegalArgumentException("Invalid SNBT key escape");
                c=key.charAt(i);
                if(c!=quote&&c!='\\')throw new IllegalArgumentException("Invalid SNBT key escape");
            }else if(c==quote)throw new IllegalArgumentException("Invalid SNBT key quote");
            result.append(c);
        }
        return result.toString();
    }
}
