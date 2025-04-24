/**
 * Carefully crafted by
 * Rogitha Luecke
 * Landen Hawley
 * and the submitter
 */
package semant;

import ast.*;

import java.util.Hashtable;

import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;

/**
 * Builds a class environment for a program,
 * it's class, and their fields.
 */
public class ClassEnvVisitor extends SemanticVisitor {

    ClassTreeNode classTreeNode;

    /**
     * Initializes this class environment visitor
     *
     * @param classMap     A map of class names to class nodes.
     *                     This must contain all
     *                     classes in the program.
     * @param errorHandler The error handler where all
     *                     type check errors will be registered.
     */
    public ClassEnvVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        super(classMap, errorHandler);
    }

    /**
     * Registers a semantic error.
     *
     * @param node         The node with the error.
     * @param errorMessage The error message.
     */
    private void registerError(
            ASTNode node,
            String errorMessage
    ) {
        registerError(
                classTreeNode,
                node,
                errorMessage
        );
    }

    /**
     * Visit a class node
     *
     * @param node the class node
     * @return null
     */
    public Object visit(Class_ node) {
        classTreeNode = classMap.get(node.getName());
        enterScope(classTreeNode);
        node.getMemberList().accept(this);
        return null;
    }

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return null
     */
    public Object visit(Field node) {
        String fieldName = node.getName();
        if (!hasValidName(fieldName)) {
            registerError(
                    node,
                    "fields cannot be named '" +
                            node.getName() + "'"
            );
        }

        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        if (varSymbolTable.peek(fieldName) != null) {
            registerError(
                    node,
                    "field '" + node.getName() +
                            "' is already defined in class '" +
                            classTreeNode.getName() + "'"
            );
        }

        if (!typeExists(node.getType())) {
            registerError(
                    node,
                    "type '" + node.getType() +
                            "' of field '" + node.getName() +
                            "' is undefined"
            );
        }

        varSymbolTable.add("this." + fieldName, node);
        varSymbolTable.add(fieldName, node);
        return null;
    }

    /**
     * Visit a method node
     *
     * @param methodNode the method node
     * @return null
     */
    public Object visit(Method methodNode) {
        String methodName = methodNode.getName();
        String expectedMethodReturn = methodNode.getReturnType();
        String methodReturnType = methodNode.getReturnType();
        boolean addToSymbolTable = true;
        if (!typeExists(methodReturnType) &&
                !methodReturnType.equals("void")
        ) {
            registerError(
                    methodNode,
                    "return type '" + expectedMethodReturn
                            + "' of method '" + methodName +
                            "' is undefined"
            );
            addToSymbolTable = false;

        }

        if (!hasValidName(methodName)) {
            registerError(
                    methodNode,
                    "methods cannot be named '" +
                            methodName + "'"
            );
            addToSymbolTable = false;
        }

        SymbolTable methodSymbolTable
                = classTreeNode.getMethodSymbolTable();
        if (methodSymbolTable.peek(methodName) != null) {
            registerError(
                    methodNode,
                    "method '" + methodNode.getName() +
                            "' is already defined in class '" +
                            classTreeNode.getName() + "'"
            );
            addToSymbolTable = false;
        }

        if (!methodPassesSuperCheck(
                classTreeNode.getName(),
                methodNode
        )) {
            addToSymbolTable = false;
        }
        if (addToSymbolTable) {
            methodSymbolTable.add(
                    methodNode.getName(),
                    methodNode
            );
        }
        return null;
    }

}