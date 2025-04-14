package semant;

import ast.*;
import util.ClassTreeNode;
import util.SymbolTable;

import java.util.Hashtable;

public class ClassEnvVisitor extends SemanticVisitor {

    ClassTreeNode classTreeNode;

    public ClassEnvVisitor(
            Hashtable<String, ClassTreeNode> classMap
    ) {
        super(classMap);
    }

    /**
     * Visit a class node
     *
     * @param node the class node
     * @return result of the visit
     */
    public Object visit(Class_ node) {
        classTreeNode = classMap.get(node.getName());
        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        methodSymbolTable.enterScope();
        varSymbolTable.enterScope();
        node.getMemberList().accept(this);

       // TODO these will make parent lookups fail
       // methodSymbolTable.exitScope();
       // varSymbolTable.exitScope();
            return null;
    }

    /** Visit a field node
     * @param node the field node
     * @return result of the visit
     * */
    public Object visit(Field node) {
        String fieldName = node.getName();
        if (!hasValidName(fieldName)) {
            // TODO Invalid method name
            return null;
        }

        SymbolTable varSymbolTable = classTreeNode.getVarSymbolTable();
        if (varSymbolTable.peek(fieldName) != null) {
            // TODO Var was already declared
            return null;
        }

        if(!typeExists(node.getType())){
            // TODO Type does not exist
            return null;
        }
        varSymbolTable.add("this." + fieldName, node);
        varSymbolTable.add(fieldName, node);
        return null;
    }

    /**
     * Visit a method node
     *
     * @param methodNode the method node
     * @return result of the visit
     */
    public Object visit(Method methodNode) {
        String methodName = methodNode.getName();
        if (!hasValidName(methodName)) {
            // TODO Invalid method name
            return null;
        }

        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        if (methodSymbolTable.peek(methodName) != null) {
            // TODO Method was already declared
            return null;
        }

        String methodReturnType = methodNode.getReturnType();
        if (!typeExists(methodReturnType) &&
                !methodReturnType.equals("void")
        ) {
            // TODO Return type does not exist
            return null;
        }

        // Check super for the method
        if (!methodPassesSuperCheck(
                classTreeNode.getName(),
                methodNode
        )) {
            // TODO Super field does not match
            return null;
        }

        // Method is valid
        methodSymbolTable.add(
                methodNode.getName(),
                methodNode
        );
        return null;
    }

}
