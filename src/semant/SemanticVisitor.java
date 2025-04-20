package semant;

import ast.*;
import java.util.Arrays;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;
import util.ClassTreeNode;
import util.ErrorHandler;
import visitor.Visitor;

public class SemanticVisitor extends Visitor {

    final Hashtable<String, ClassTreeNode> classMap;
    private final ErrorHandler errorHandler;

    public SemanticVisitor(Hashtable<String, ClassTreeNode> classMap, ErrorHandler errorHandler) {
        this.classMap = classMap;
        this.errorHandler = errorHandler;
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
 public String getConstType(Expr node){
         if(node instanceof ConstBooleanExpr){
            return "boolean";
         }
         else if(node instanceof ConstStringExpr){
            return "String";
         }
         else if(node instanceof ConstIntExpr){
            return "int";
         }

     }
    protected boolean typeConforms(String sub, String sup) {
        if (sub.equals(sup)) {
            return true;
        }

        if (sub.equals("null") && isReferenceType(sup)) {
            return true;
        }

        boolean subIsArray = sub.endsWith("[]");
        boolean supIsArray = sup.endsWith("[]");
        if (supIsArray == !subIsArray
                && !sub.equals("Object")
                && !sup.equals("Object")) {
            return false;
        }
        if (subIsArray) {
            sub = sub.substring(0, sub.length() - 2);
        }
        if (supIsArray) {
            sup = sup.substring(0, sup.length() - 2);
        }
        

        ClassTreeNode subNode = classMap.get(sub);
        ClassTreeNode superNode = classMap.get(sup);
        if (subNode == null || superNode == null) {
            return false;
        }
        ClassTreeNode parent = subNode.getParent();
        while (parent != null && !parent.getName().equals(sup)) {
            parent = parent.getParent();
        }
        return parent != null && parent.getName().equals(sup);
    }

    protected boolean typeExists(String type) {
        String type_ = type;
        if (type.endsWith("[]")) {
            type_ = type.substring(0, type.length() - 2);
        }
        return isPrimitive(type_) || classMap.containsKey(type_);
    }

    protected boolean isReferenceType(String type) {
        String type_ = type;
        if (type.endsWith("[]")) {
            type_ = type.substring(0, type.length() - 2);
            return classMap.containsKey(type_) || isPrimitive(type_);
        }
        return classMap.containsKey(type_);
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
                        "overriding method '"+methodNode.getName()+"' has "+ methodNode.getFormalList().getSize() 
                        +" formals, which differs from the inherited method ("+superMethod.getFormalList().getSize()+")"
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
                        "overriding method '"+methodNode.getName()+"' has formal type '" 
                        +methodFormal.getType()+"' for formal "+index +
                        ", which differs from the inherited method's formal type '"+
                        superFormal.getType()+"'");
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
                        "overriding method '" + methodNode.getName() +"' has return type '"+ methodReturnType 
                        +"', which differs from the inherited method's return type '"+superMethodReturnType+"'");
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
