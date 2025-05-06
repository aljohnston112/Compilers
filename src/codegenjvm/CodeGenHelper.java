package codegenjvm;

import ast.*;

import java.util.Iterator;

public class CodeGenHelper {


    static String convertTypeToDescriptor(String type) {
        switch (type) {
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
                if (type.contains("[]")) {
                    description += "[";
                    type = type.substring(0, type.length() - 2);
                }
                description += "L";
                description += getFullyQualifiedType(type);
                description += ";";
                return description;
        }
    }

    static String getFullyQualifiedType(String type) {
        // TODO other built-ins?
        switch (type) {
            case "Object":
                return "java/lang/Object";
            case "String":
                return "java/lang/String";
            default:
                return type;
        }
    }

    public static String convertActualListToDescriptor(
            ExprList actualList
    ) {
        StringBuilder descriptor = new StringBuilder();
        Iterator<ASTNode> it = actualList.getIterator();
        while (it.hasNext()) {
            descriptor.append(
                    convertTypeToDescriptor(
                            ((Expr) it.next()).getExprType()
                    )
            );
        }
        return descriptor.toString();
    }

    public static String convertFormalListToDescriptor(
            FormalList formalList
    ) {
        StringBuilder descriptor = new StringBuilder();
        Iterator<ASTNode> it = formalList.getIterator();
        while (it.hasNext()) {
            descriptor.append(
                    convertTypeToDescriptor(
                            ((Formal) it.next()).getType()
                    )
            );
        }
        return descriptor.toString();
    }
}