package net.ncplanner.ncpf.structure.module;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.TypeAdapter;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.ncplanner.ncpf.registry.NcpfRegistered;

/** Ordered, non-spatial properties and their game placement mappings. */
@NcpfRegistered("ncpf:multipart")
public class MultipartModule implements NcpfModule{
    public Property[] properties;

    public static class Property{
        public String name;
        public Choice[] values;
        public Mapping mapping;
    }
    public static class Choice{
        public String name;
        public Object value;
    }
    public static class Mapping{
        public String type;
        public String key;
        @JsonAdapter(IntegerAdapter.class) public Integer index;
    }
    /** Keep definition indices as strict as design indices, including tree-based decoding. */
    public static class IntegerAdapter extends TypeAdapter<Integer>{
        @Override
        public Integer read(JsonReader reader) throws IOException{
            var value=JsonParser.parseReader(reader);
            try{
                if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber())throw new ArithmeticException();
                return value.getAsBigDecimal().intValueExact();
            }catch(RuntimeException ex){throw new JsonParseException("Multipart indices must be integers",ex);}
        }
        @Override
        public void write(JsonWriter writer, Integer value) throws IOException{
            if(value==null)writer.nullValue();else writer.value(value);
        }
    }
    public void validate(){
        if(properties==null||properties.length==0)throw new IllegalArgumentException("Multipart properties must not be empty");
        var names = new HashSet<String>();
        var destinations = new HashSet<String>();
        Map<String, HashSet<Integer>> arrays = new LinkedHashMap<>();
        for(Property p : properties){
            if(p==null||p.name==null||p.name.isBlank()||!names.add(p.name))throw new IllegalArgumentException("Missing or duplicate multipart property name");
            if(p.values==null||p.values.length==0)throw new IllegalArgumentException("Invalid multipart choices: "+p.name);
            Mapping m = p.mapping;
            if(m==null||m.type==null||m.key==null||m.key.isBlank())throw new IllegalArgumentException("Missing multipart mapping: "+p.name);
            switch(m.type){
                case "blockstate" -> {
                    if(m.index!=null)throw new IllegalArgumentException("Blockstate mapping cannot have an index");
                }
                case "nbt_byte_array" -> {
                    if(m.index==null||m.index<0)throw new IllegalArgumentException("Invalid byte-array index");
                    arrays.computeIfAbsent(m.key, k -> new HashSet<>()).add(m.index);
                }
                default -> throw new IllegalArgumentException("Unsupported multipart mapping: "+m.type);
            }
            if(!destinations.add(m.type+":"+m.key+":"+m.index))throw new IllegalArgumentException("Conflicting multipart mapping: "+p.name);
            var choices = new HashSet<String>();
            for(Choice c : p.values){
                if(c==null||c.name==null||c.name.isBlank()||!choices.add(c.name))throw new IllegalArgumentException("Missing or duplicate choice name: "+p.name);
                if(m.type.equals("nbt_byte_array"))byteValue(c.value);
                else if(!(c.value instanceof String)&&!(c.value instanceof Boolean)&&!(c.value instanceof Number))throw new IllegalArgumentException("Invalid blockstate value: "+p.name);
                else if(c.value instanceof Number)integerValue(c.value);
            }
        }
        for(var indices : arrays.values())for(int i=0;i<indices.size();i++)if(!indices.contains(i))throw new IllegalArgumentException("Byte-array mappings must cover every index starting at zero");
    }
    public int[] selections(int[] selected){
        validate();
        if(selected==null)throw new IllegalArgumentException("Missing multipart selections");
        if(selected.length!=properties.length)throw new IllegalArgumentException("Incorrect multipart property count");
        int[] result = new int[properties.length];
        for(int i=0;i<result.length;i++){
            result[i] = selected[i];
            if(result[i]<0||result[i]>=properties[i].values.length)throw new IllegalArgumentException("Invalid choice index for "+properties[i].name);
        }
        return result;
    }
    /** Convert selections between definitions by stable names, never by old indices. */
    public int[] remap(int[] selected, MultipartModule target){
        int[] source = selections(selected);
        target.validate();
        int[] result = new int[target.properties.length];
        if(properties.length!=target.properties.length)throw new IllegalArgumentException("Multipart property sets differ");
        for(int i=0;i<properties.length;i++){
            String choice = properties[i].values[source[i]].name;
            int propertyIndex = -1, choiceIndex = -1;
            for(int j=0;j<target.properties.length;j++)if(properties[i].name.equals(target.properties[j].name))propertyIndex=j;
            if(propertyIndex<0)throw new IllegalArgumentException("Missing target property: "+properties[i].name);
            for(int j=0;j<target.properties[propertyIndex].values.length;j++)if(choice.equals(target.properties[propertyIndex].values[j].name))choiceIndex=j;
            if(choiceIndex<0)throw new IllegalArgumentException("Missing target choice: "+choice);
            result[propertyIndex]=choiceIndex;
        }
        return result;
    }
    public static int integerValue(Object value){
        if(!(value instanceof Number n)||!Double.isFinite(n.doubleValue())||n.doubleValue()!=Math.rint(n.doubleValue())||n.doubleValue()<Integer.MIN_VALUE||n.doubleValue()>Integer.MAX_VALUE)throw new IllegalArgumentException("Expected a 32-bit integer");
        return ((Number)value).intValue();
    }
    public static byte byteValue(Object value){
        int v = integerValue(value);
        if(v<Byte.MIN_VALUE||v>Byte.MAX_VALUE)throw new IllegalArgumentException("Expected a signed byte");
        return (byte)v;
    }
}
