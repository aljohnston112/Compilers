package semant;

import ast.*;
import util.ClassTreeNode;
import util.ErrorHandler;
import visitor.Visitor;

import java.util.Arrays;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;

public class SemanticVisitor extends Visitor {

    private final ErrorHandler errorHandler;
    final Hashtable<String, ClassTreeNode> classMap;

    public SemanticVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        this.classMap = classMap;
        this.errorHandler = errorHandler;
    }

    public String getConstType(Expr node) {
        if (node instanceof ConstBooleanExpr) {
            return "boolean";
        } else if (node instanceof ConstStringExpr) {
            return "String";
        } else if (node instanceof ConstIntExpr) {
            return "int";
        }
        return null;
    }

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

    protected boolean isArray(String type) {
        return type.endsWith("[]");
    }

    protected String getElementType(String arrayType) {
        return arrayType.substring(0, arrayType.length() - 2);
    }

    protected boolean isDownCast(String exprType, String castType) {
        if(exprType.equals("Object") || castType.equals("Object")){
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
        if(superIsArray != subIsArray){
            return false;
        }
        ClassTreeNode castTypeNode = classMap.get(castType);
        if(castTypeNode == null){
            return false;
        }

        ClassTreeNode parent = castTypeNode.getParent();
        while(parent != null && !parent.getName().equals(exprType)){
            parent = parent.getParent();
        }
        return parent != null && parent.getName().equals(exprType);
    }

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

        if (superIsArray && !subIsArray&& !subClass.equals("Object")){
            return false;
        }

        if(superClass.equals("Object") &&
                subIsArray &&
                !isPrimitive(subClass)
        ){
            return true;
        }

        if(subIsArray && superIsArray){
            return typeConforms(subClass, superClass);
        }

        ClassTreeNode subNode = classMap.get(subClass);
        ClassTreeNode superNode = classMap.get(superClass);
        if (subNode == null || superNode == null) {
            // Unknown type
            return false;
        }

        // Check if the subclass has a parent with the given super class
        boolean isSubclass = false;
        ClassTreeNode parent = subNode.getParent();
        while (parent != null && !isSubclass) {
            isSubclass = parent.getName().equals(superClass);
            parent = parent.getParent();
        }
        return isSubclass;
    }

    protected boolean typeExists(String type) {
        if (isArray(type)) {
            type = getElementType(type);
        }
        return isPrimitive(type) ||
                classMap.containsKey(type) ||
                type.equals("null");
    }

    protected boolean isReferenceType(String type) {
        if (isArray(type)) {
            return typeExists(getElementType(type));
        }
        return classMap.containsKey(type);
    }

    static boolean isPrimitive(String type) {
        return type.equals("boolean") || type.equals("int");
    }

    private static boolean formalsMatch(
            Method method,
            Method superMethod
    ) {
        FormalList superFormalList = superMethod.getFormalList();
        FormalList methodFormalList = method.getFormalList();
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
        Object lookedUpMethod = null;
        while (lookedUpMethod == null && parentClass != null) {
            lookedUpMethod = parentClass
                    .getMethodSymbolTable()
                    .lookup(methodNode.getName());
            parentClass = parentClass.getParent();
        }
        if(lookedUpMethod == null && parentClass == null){
            return true;
        }

        if (lookedUpMethod == null && parentClass != null) {
            // TODO Method not found in super
            return false;
        }
        if (!(lookedUpMethod instanceof Method superMethod)) {
            // TODO Method name matches a var declaration in super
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
        return true;
    }

}
