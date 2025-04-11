package semant;

import ast.ASTNode;
import ast.Formal;
import ast.FormalList;
import ast.Method;
import util.ClassTreeNode;
import visitor.Visitor;

import java.util.Arrays;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;

public class SemanticVisitor extends Visitor {

    final Hashtable<String, ClassTreeNode> classMap;


    public SemanticVisitor(Hashtable<String, ClassTreeNode> classMap) {
        this.classMap = classMap;
    }

    protected boolean hasValidName(String name) {
        List<String> keywords = Arrays.asList(
                "boolean",
                "break",
                "class",
                "else",
                "extends",
                "false",
                "for",
                "if",
                "instanceof",
                "new",
                "null",
                "return",
                "super",
                "this",
                "true",
                "while"
        );
        return !keywords.contains(name);
    }

    protected boolean typeExists(String type) {
        String type_ = type;
        if(type.endsWith("[]")){
            type_ = type.substring(0, type.length() - 2);
        }
        return type_.equals("boolean") ||
                type_.equals("int") ||
                classMap.containsKey(type_);
    }

    private static boolean formalsMatch(
            Method methodNode,
            Method superMethod
    ) {
        FormalList superFormalList = superMethod.getFormalList();
        FormalList methodFormalList = methodNode.getFormalList();
        int superFormalListSize = superFormalList.getSize();
        int methodFormalListSize = methodFormalList.getSize();
        boolean formalsMatch =
                superFormalListSize == methodFormalListSize;

        Iterator<ASTNode> superFormalsIterator =
                superFormalList.getIterator();
        Iterator<ASTNode> methodFormalsIterator =
                methodFormalList.getIterator();
        while (formalsMatch && superFormalsIterator.hasNext()) {
            Formal superFormal =
                    (Formal) superFormalsIterator.next();
            Formal methodFormal =
                    (Formal) methodFormalsIterator.next();
            formalsMatch = superFormal.getType()
                    .equals(methodFormal.getType());
        }
        return formalsMatch;
    }

    protected boolean methodPassesSuperCheck(
            String className,
            Method methodNode
    ) {
        String methodReturnType = methodNode.getReturnType();
        ClassTreeNode thisClass = classMap.get(className);
        ClassTreeNode parentClass = thisClass.getParent();
        Object lookedUpNode = null;
        while(lookedUpNode == null && parentClass != null){
            lookedUpNode = parentClass
                    .getMethodSymbolTable()
                    .lookup(methodNode.getName());
            parentClass = parentClass.getParent();
        }
        if (lookedUpNode != null) {
            if (!(lookedUpNode instanceof Method superMethod)) {
                // TODO Method name matches another declaration in super
                return false;
            }

            String superMethodReturnType = superMethod.getReturnType();
            if (!superMethodReturnType.equals(methodReturnType)) {
                // TODO Return type does not match super declaration
                return false;
            }

            boolean formalsMatch = formalsMatch(
                    methodNode,
                    superMethod
            );
            if (!formalsMatch) {
                // TODO The formals do not match
                return false;
            }
        }
        return true;
    }

}
