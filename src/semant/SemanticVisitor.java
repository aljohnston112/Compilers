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

public class SemanticVisitor extends Visitor {

    protected final ErrorHandler errorHandler;
    protected final int ERROR_TYPE;

    final Hashtable<String, ClassTreeNode> classMap;

    public SemanticVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        this.classMap = classMap;
        this.errorHandler = errorHandler;
        ERROR_TYPE = errorHandler.SEMANT_ERROR;
    }

    void registerError(
            ClassTreeNode classTreeNode,
            ASTNode node,
            String errorMessage
    ) {
        errorHandler.register(
                ERROR_TYPE,
                classTreeNode.getASTNode().getFilename(),
                node.getLineNum(),
                errorMessage
        );
    }

    protected void enterScope(ClassTreeNode node) {
        node.getVarSymbolTable().enterScope();
        node.getMethodSymbolTable().enterScope();
    }

    protected void exitScope(ClassTreeNode node) {
        node.getVarSymbolTable().exitScope();
        node.getMethodSymbolTable().exitScope();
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
        return isPrimitive(type) || isReferenceType(type);
    }

    protected boolean isNull(String type){
        return type.equals("null");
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
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classMap.get(className).getASTNode().getFilename(),
                    methodNode.getLineNum(),
                    "overriding method '" +
                            methodNode.getName() + "' has " +
                            methodNode.getFormalList().getSize() +
                            " formals, which differs from the " +
                            "inherited method (" +
                            superMethod.getFormalList().getSize() +
                            ")"
            );
        }
        Iterator<ASTNode> superFormalsIterator
                = superFormalList.getIterator();
        Iterator<ASTNode> methodFormalsIterator
                = methodFormalList.getIterator();
        int index=0;
        while (superFormalsIterator.hasNext()) {
            index++;
            Formal superFormal
                    = (Formal) superFormalsIterator.next();
            Formal methodFormal
                    = (Formal) methodFormalsIterator.next();
            formalsMatch = superFormal.getType()
                    .equals(methodFormal.getType()) && formalsMatch;
            if(!superFormal.getType()
                    .equals(methodFormal.getType())){
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classMap.get(className).getASTNode().getFilename(),
                        methodNode.getLineNum(),
                        "overriding method '" +
                                methodNode.getName() +
                                "' has formal type '" +
                                methodFormal.getType() +
                                "' for formal "+index +
                                ", which differs from the " +
                                "inherited method's formal type '" +
                                superFormal.getType() + "'"
                );
            }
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
        boolean methodPassesSuperCheck = true;
        Object lookedUpNode = null;
        while (lookedUpNode == null && parentClass != null) {
            lookedUpNode = parentClass
                    .getMethodSymbolTable()
                    .lookup(methodNode.getName());
            parentClass = parentClass.getParent();
        }
        if (lookedUpNode != null) {
            if (!(lookedUpNode instanceof Method superMethod)) {
                return false;
            }

            String superMethodReturnType = superMethod.getReturnType();
            if (!superMethodReturnType.equals(methodReturnType)) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        thisClass.getASTNode().getFilename(),
                        methodNode.getLineNum(),
                        "overriding method '" +
                                methodNode.getName() +
                                "' has return type '" +
                                methodReturnType +
                                "', which differs from the " +
                                "inherited method's return type '" +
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

    protected boolean varPassesSuperCheck(
            DeclStmt varStmt,
            String className
    ) {
        ClassTreeNode thisClass = classMap.get(className);
        ClassTreeNode parentClass = thisClass.getParent();
        boolean varPassesSuperCheck = true;
        Object lookedUpNode = null;
        while (lookedUpNode == null && parentClass != null) {
            lookedUpNode = parentClass
                    .getVarSymbolTable()
                    .lookup(varStmt.getName());
            parentClass = parentClass.getParent();
        }
        if (lookedUpNode != null) {
            String superType;
            if(lookedUpNode instanceof Field field){
                superType = field.getType();
            } else {
                throw new RuntimeException("Unhandled type");
            }
            varPassesSuperCheck = superType.equals(varStmt.getType());
        }

        return varPassesSuperCheck;
    }

}
