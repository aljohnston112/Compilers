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
                description += getFullyQualifiedType(type);
                description += ";";
                return description;
        }
    }

    static String getFullyQualifiedType(String type){
        // TODO other built-ins?
        switch (type){
            case "Object":
                return "java/lang/Object";
            default:
                return type;
        }
    }

}