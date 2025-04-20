package semant;

import ast.*;
import java.util.Hashtable;
import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;

public class ClassEnvVisitor extends SemanticVisitor {

    private final ErrorHandler errorHandler;
    ClassTreeNode classTreeNode;

    public ClassEnvVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        super(classMap, errorHandler);
        this.errorHandler = errorHandler;

    }

    /**
     * Visit a class node
     *
     * @param node the class node
     * @return result of the visit
     */
    public Object visit(Class_ node) {
        classTreeNode = classMap.get(node.getName());
        SymbolTable methodSymbolTable
                = classTreeNode.getMethodSymbolTable();
        SymbolTable varSymbolTable
                = classTreeNode.getVarSymbolTable();
        methodSymbolTable.enterScope();
        varSymbolTable.enterScope();
        node.getMemberList().accept(this);

        // TODO these will make parent lookups fail
        // methodSymbolTable.exitScope();
        // varSymbolTable.exitScope();
        return null;
    }

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return result of the visit
     *
     */
    public Object visit(Field node) {
        String fieldName = node.getName();
        if (!hasValidName(fieldName)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "fields cannot be named '" + node.getName() + "'");
        }

        SymbolTable varSymbolTable = classTreeNode.getVarSymbolTable();
        if (varSymbolTable.peek(fieldName) != null) {

            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "field '" + node.getName() + "' is already defined in class '" + classTreeNode.getName() + "'");
        }
        if (!typeExists(node.getType())) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + node.getType() + "' of field '" + node.getName() + "' is undefined");
        }
            if (node.getInit() != null) {
                
                if (!node.getType().equals(node.getInit().getExprType())) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "expression type '" + getConstType(node.getInit()) + "' of field '" + node.getName() + "' does not match declared type '" + node.getType() + "'");
                }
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
        String expectedMethodReturn = methodNode.getReturnType();
        String methodReturnType = methodNode.getReturnType();
        Boolean addToSymbolTable = true;
        if (!typeExists(methodReturnType)
                && !methodReturnType.equals("void")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    methodNode.getLineNum(),
                    "return type '" + expectedMethodReturn
                    + "' of method '" + methodName + "' is undefined"
            );
            addToSymbolTable = false;

        }
        if (!hasValidName(methodName)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    methodNode.getLineNum(),
                    "methods cannot be named '" + methodName + "'");
            addToSymbolTable = false;
        }

        SymbolTable methodSymbolTable
                = classTreeNode.getMethodSymbolTable();
        if (methodSymbolTable.peek(methodName) != null) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    methodNode.getLineNum(),
                    "method '" + methodNode.getName() + "' is already defined in class '" + classTreeNode.getName() + "'"
            );
            addToSymbolTable = false;
        }

        // Check super for the method
        if (!methodPassesSuperCheck(
                classTreeNode.getName(),
                methodNode
        )) {
            //errors taken care of in semantic visitor, but do not add to table
            addToSymbolTable = false;
        }
        if (addToSymbolTable) {
            // Method is valid
            methodSymbolTable.add(
                    methodNode.getName(),
                    methodNode
            );
        }
        return null;
    }

}
