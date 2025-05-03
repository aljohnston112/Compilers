package codegenjvm;

import ast.*;

public class CodeGenHelper {
    

    static String convertTypeToDescriptor(String type){
        switch(type){
            case "int": 
                return "I";
            case "boolean":
                return "Z";
            case "void":
                return "V";

            case "int[]": 
                return "[I";
            case "boolean[]":
                return "[Z";

            default:
                // In the case of an object
                // Type should be good if type checker passed
                String description = "";
                if(type.contains("[]")){
                    description += "[";
                }
                description += "L";

                // Uh find object info

                description += ";";
            
        }
        return null;
    }

    static String convertMethodToDescriptor(Method node){
        return null;
    }
}
