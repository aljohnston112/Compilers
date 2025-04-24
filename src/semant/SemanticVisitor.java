/**
 * Carefully crafted by
 * Rogitha Luecke
 * Landen Hawley
 * and the submitter
 */
package semant;

import ast.*;
import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;
import visitor.Visitor;

import java.util.Arrays;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;

/**
 * A base class with utility methods for semantic visitors.
 */
public class SemanticVisitor extends Visitor {

    protected final ErrorHandler errorHandler;

    final Hashtable<String, ClassTreeNode> classMap;

    /**
     * Initializes this semantic visitor
     *
     * @param classMap     A map of class names to class nodes.
     *                     This must contain all
     *                     classes in the program.
     * @param errorHandler The error handler where all
     *                     type check errors will be registered.
     */
    public SemanticVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        this.classMap = classMap;
        this.errorHandler = errorHandler;
    }

    /**
     * Registers a semantic error with the error handler.
     *
     * @param classTreeNode The class node that has the error.
     * @param node          The ast node that has the error.
     * @param errorMessage  The error message.
     */
    void registerError(
            ClassTreeNode classTreeNode,
            ASTNode node,
            String errorMessage
    ) {
        errorHandler.register(
                errorHandler.SEMANT_ERROR,
                classTreeNode.getASTNode().getFilename(),
                node.getLineNum(),
                errorMessage
        );
    }

    /**
     * Enter a new scope.
     *
     * @param node The class to start a new scope in.
     */
    protected void enterScope(ClassTreeNode node) {
        node.getVarSymbolTable().enterScope();
        node.getMethodSymbolTable().enterScope();
    }

    /**
     * Exits the current scope.
     *
     * @param node The class to exit the current scope of.
     */
    protected void exitScope(ClassTreeNode node) {
        node.getVarSymbolTable().exitScope();
        node.getMethodSymbolTable().exitScope();
    }

    /**
     * Checks whether a name is a valid identifier.
     *
     * @param name The name to check for validity.
     * @return true if the name was valid, else false.
     */
    protected static boolean hasValidName(String name) {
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

    /**
     * Checks whether the given type is an array.
     *
     * @param type The type to check.
     * @return true if the type is an array, else false.
     */
    protected boolean isArray(String type) {
        return type.endsWith("[]");
    }

    /**
     * Gets the base type of the array.
     * This method only works on array type.
     *
     * @param arrayType The array type to get the element type of.
     * @return The element type of the array.
     */
    protected String getElementType(String arrayType) {
        return arrayType.substring(0, arrayType.length() - 2);
    }

    /**
     * Checks whether a case is a downcast.
     *
     * @param exprType The type of the expression being cast.
     * @param castType The type the expression is being cast to.
     * @return true if the case is a down cast, else false.
     */
    protected boolean isDownCast(String exprType, String castType) {
        if (exprType.equals("Object") || castType.equals("Object")) {
            return true;
        }

        boolean subIsArray = isArray(exprType);
        boolean superIsArray = isArray(castType);
        if (subIsArray) {
            exprType = getElementType(exprType);
        }
        if (superIsArray) {
            castType = getElementType(castType);
        }
        if (superIsArray != subIsArray) {
            return false;
        }
        ClassTreeNode castTypeNode = classMap.get(castType);
        if (castTypeNode == null) {
            return false;
        }

        ClassTreeNode parent = castTypeNode.getParent();
        while (parent != null && !parent.getName().equals(exprType)) {
            parent = parent.getParent();
        }
        return parent != null && parent.getName().equals(exprType);
    }

    /**
     * Checks whether one type conforms to another.
     *
     * @param subClass   The subclass.
     * @param superClass The super class.
     * @return true if the subclass conforms
     * to the super class, else false.
     */
    protected boolean typeConforms(
            String subClass,
            String superClass
    ) {
        if (subClass.equals(superClass)) {
            return true;
        }

        if (subClass.equals("null") &&
                (isReferenceType(superClass) || isArray(subClass))) {
            return true;
        }

        boolean subIsArray = isArray(subClass);
        boolean superIsArray = isArray(superClass);
        if (subIsArray) {
            subClass = getElementType(subClass);
        }
        if (superIsArray) {
            superClass = getElementType(superClass);
        }

        if (superIsArray && !subIsArray && !subClass.equals("Object")) {
            return false;
        }

        if (superClass.equals("Object") &&
                subIsArray &&
                !isPrimitive(subClass)
        ) {
            return true;
        }

        if (subIsArray && superIsArray) {
            return typeConforms(subClass, superClass);
        }

        ClassTreeNode subNode = classMap.get(subClass);
        ClassTreeNode superNode = classMap.get(superClass);
        if (subNode == null || superNode == null) {
            // Unknown type
            return false;
        }

        // Check if the subclass has a
        // parent with the given super class
        boolean isSubclass = false;
        ClassTreeNode parent = subNode.getParent();
        while (parent != null && !isSubclass) {
            isSubclass = parent.getName().equals(superClass);
            parent = parent.getParent();
        }
        return isSubclass;
    }

    /**
     * Checks if a type exists
     *
     * @param type The type to check for existence.
     * @return true if the type exists, else false.
     */
    protected boolean typeExists(String type) {
        return isPrimitive(type) || isReferenceType(type);
    }

    /**
     * Checks if a type is null.
     *
     * @param type The type to check for null.
     * @return true if the type was null, else false.
     */
    protected boolean isNull(String type) {
        return type.equals("null");
    }

    /**
     * Checks if the given type is a reference type.
     *
     * @param type The type to check.
     * @return true if the type is a reference type, else false.
     */
    protected boolean isReferenceType(String type) {
        if (isArray(type)) {
            return typeExists(getElementType(type));
        }
        return classMap.containsKey(type);
    }

    /**
     * Checks if the given type is a primitive.
     *
     * @param type The type to check.
     * @return true if the type is a primitive, else false.
     */
    static boolean isPrimitive(String type) {
        return type.equals("boolean") || type.equals("int");
    }

    /**
     * Checks whether the two methods have matching formals.
     *
     * @param methodNode  One of the methods to use in the check.
     * @param superMethod The other method to use in the check.
     * @param className   The name of the class housing the method.
     * @return true if the formals match, else false.
     */
    private boolean formalsMatch(
            Method methodNode,
            Method superMethod,
            String className
    ) {
        FormalList superFormalList = superMethod.getFormalList();
        FormalList methodFormalList = methodNode.getFormalList();
        int superFormalListSize = superFormalList.getSize();
        int methodFormalListSize = methodFormalList.getSize();
        boolean formalsMatch
                = superFormalListSize == methodFormalListSize;
        if (!formalsMatch) {
            registerError(
                    classMap.get(className),
                    methodNode,
                    "overriding method '" +
                            methodNode.getName() + "' has " +
                            methodFormalListSize + " formals, " +
                            "which differs from the inherited " +
                            "method (" + superFormalListSize + ")"
            );
        }
        Iterator<ASTNode> superFormalsIterator
                = superFormalList.getIterator();
        Iterator<ASTNode> methodFormalsIterator
                = methodFormalList.getIterator();
        int index = 0;
        while (superFormalsIterator.hasNext()) {
            index++;
            Formal superFormal
                    = (Formal) superFormalsIterator.next();
            Formal methodFormal
                    = (Formal) methodFormalsIterator.next();
            String methodFormalType = methodFormal.getType();
            String superFormalType = superFormal.getType();
            formalsMatch = superFormalType.equals(methodFormalType) &&
                    formalsMatch;
            if (!superFormalType.equals(methodFormalType)) {
                registerError(
                        classMap.get(className),
                        methodNode,
                        "overriding method '" +
                                methodNode.getName() +
                                "' has formal type '" +
                                methodFormal.getType() +
                                "' for formal " + index +
                                ", which differs from the " +
                                "inherited method's formal type '" +
                                superFormal.getType() + "'"
                );
            }
        }
        return formalsMatch;
    }

    /**
     * Checks whether a method from a class
     * conforms to any super class method with the same name.
     *
     * @param className  The class with the method.
     * @param methodNode The method.
     * @return true if the method passes the super check, else false.
     */
    protected boolean methodPassesSuperCheck(
            String className,
            Method methodNode
    ) {
        boolean methodPassesSuperCheck = true;
        String methodName = methodNode.getName();
        String methodReturnType = methodNode.getReturnType();
        ClassTreeNode thisClass = classMap.get(className);
        ClassTreeNode parentClass = thisClass.getParent();
        Object parentMethod = null;
        while (parentMethod == null && parentClass != null) {
            parentMethod = parentClass
                    .getMethodSymbolTable()
                    .lookup(methodName);
            parentClass = parentClass.getParent();
        }
        if (parentMethod != null) {
            if (!(parentMethod instanceof Method superMethod)) {
                return false;
            }

            String superMethodReturnType = superMethod.getReturnType();
            if (!superMethodReturnType.equals(methodReturnType)) {
                registerError(
                        thisClass,
                        methodNode,
                        "overriding method '" +
                                methodName + "' has return type '" +
                                methodReturnType + "', which " +
                                "differs from the inherited " +
                                "method's return type '" +
                                superMethodReturnType + "'"
                );
                methodPassesSuperCheck = false;
            }

            boolean formalsMatch = formalsMatch(
                    methodNode,
                    superMethod,
                    className
            );

            if (!formalsMatch) {
                methodPassesSuperCheck = false;
            }
        }

        return methodPassesSuperCheck;
    }

}