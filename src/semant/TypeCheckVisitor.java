package semant;

import ast.*;

import java.util.*;

import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;

public class TypeCheckVisitor extends SemanticVisitor {

    private final ErrorHandler errorHandler;
    private ClassTreeNode classTreeNode;
    private boolean inLoop = false;
    private String expectedMethodReturn;
    private String methodName;

    public TypeCheckVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        super(classMap, errorHandler);
        this.errorHandler = errorHandler;
    }

    /**
     * Visit an AST node (should never be called)
     *
     * @param node the AST node
     * @return result of the visit
     */
    public Object visit(ASTNode node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a list node (should never be called)
     *
     * @param node the list node
     * @return result of the visit
     */
    public Object visit(ListNode node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a program node
     *
     * @param node the program node
     * @return result of the visit
     */
    public Object visit(Program node) {
        node.getClassList().accept(this);
        return null;
    }

    /**
     * Visit a list node of classes
     *
     * @param node the class list node
     * @return result of the visit
     */
    public Object visit(ClassList node) {
        for (Iterator<ASTNode> it = node.getIterator(); it.hasNext(); )
            it.next().accept(this);
        return null;
    }

    public Object visit(Class_ node) {
        classTreeNode = classMap.get(node.getName());
        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        methodSymbolTable.enterScope();
        varSymbolTable.enterScope();
        node.getMemberList().accept(this);
        return null;
    }

    /**
     * Visit a list node of members
     *
     * @param node the member list node
     * @return result of the visit
     */
    public Object visit(MemberList node) {
        for (Iterator<ASTNode> it = node.getIterator(); it.hasNext(); )
            it.next().accept(this);
        return null;
    }

    /**
     * Visit a member node (should never be called)
     *
     * @param node the member node
     * @return result of the visit
     */
    public Object visit(Member node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    public void fieldErrorCheck(Field node) {

        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        String nodeName = node.getName();
        String nodeType = node.getType();

        if (node.getInit() != null) {
            String rhsType = (String) node.getInit().accept(this);
            if (!rhsType.equals(nodeType)) {
                if (rhsType.equals("void")) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "expression type '" + rhsType +
                                    "' of field '" + nodeName +
                                    "' cannot be void"
                    );
                } else if (isPrimitive(nodeType)) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "expression type '" + rhsType +
                                    "' of field '" + nodeName +
                                    "' does not match declared type '" +
                                    nodeType + "'"
                    );
                } else if (!typeConforms(rhsType, nodeType)) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "expression type '" + rhsType +
                                    "' of field '" + nodeName +
                                    "' does not conform to declared type '" +
                                    nodeType + "'"
                    );
                }
            }
        }

        if (methodSymbolTable.peek(nodeName) != null) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "field '" + node.getName() +
                            "' is already defined in class '" +
                            classTreeNode.getName() + "'"
            );
        }
    }

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return result of the visit
     */
    public Object visit(Field node) {
        fieldErrorCheck(node);
        if (node.getInit() != null) {
            node.getInit().accept(this);
        }
        //classTreeNode.getMethodSymbolTable().add(node.getName(), node);
        return null;
    }

    /**
     * Visit a method node
     *
     * @param node the method node
     * @return result of the visit
     */
    public Object visit(Method node) {
        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        methodSymbolTable.enterScope();
        varSymbolTable.enterScope();
        node.getFormalList().accept(this);
        StmtList stmtList = node.getStmtList();
        expectedMethodReturn = node.getReturnType();
        methodName = node.getName();
        stmtList.accept(this);

        methodSymbolTable.exitScope();
        varSymbolTable.exitScope();
        return null;
    }

    /**
     * Visit a list node of formals
     *
     * @param node the formal list node
     * @return result of the visit
     */
    public Object visit(FormalList node) {
        Set<String> formalNames = new HashSet<>();
        for (Iterator<ASTNode> it = node.getIterator(); it.hasNext(); ) {
            Formal formalNode = (Formal) it.next();
            String formalName = formalNode.getName();
            formalNode.accept(this);
            /*
             * I don't think we need the following if statement,
             * but I won't delete it incase
             */
            // if (!((Boolean) formalNode.accept(this))) {
            //     errorHandler.register(
            //             errorHandler.SEMANT_ERROR,
            //             classTreeNode.getASTNode().getFilename(),
            //             node.getLineNum(),
            //             "variables cannot be named '" + formalName + "'");
            //     return null;
            // }

            if (!formalNames.add(formalName)) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "formal '" + formalName +
                                "' is multiply defined"
                );
                return null;
            }
            classTreeNode.getVarSymbolTable().add(
                    formalName,
                    formalNode
            );
        }
        return null;
    }

    /**
     * Visit a formal node
     *
     * @param node the formal node
     * @return True if the formal has a valid name, else False.
     */
    public Object visit(Formal node) {
        if (!isPrimitive(node.getType()) && !isReferenceType(node.getType())) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + node.getType() +
                            "' of formal '" + node.getName() +
                            "' is undefined"
            );
        }
        if (!hasValidName(node.getName())) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "formals cannot be named '" +
                            node.getName() + "'"
            );
            return false;
        }

        return true;
    }

    /**
     * Visit a list node of statements
     *
     * @param node the statement list node
     * @return result of the visit
     */
    public Object visit(StmtList node) {
        String returnType = "void";
        for (Iterator<ASTNode> it = node.getIterator(); it.hasNext(); ) {
            Stmt stmt = (Stmt) it.next();
            stmt.accept(this);
            if (stmt instanceof ReturnStmt returnStmt) {
                Expr returnExpr = returnStmt.getExpr();
                if (returnExpr != null) {
                    returnType = returnExpr.getExprType();
                }
                if (it.hasNext()) {
                    // TODO return was not the last statement
                }
            }
        }
        return returnType;
    }

    /**
     * Visit a statement node (should never be calle)
     *
     * @param node the statement node
     * @return result of the visit
     */
    public Object visit(Stmt node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    private boolean declStmtErrorCheck(DeclStmt node) {
        boolean isValid = true;
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        String rhsType = (String) node.getInit().accept(this);
        String nodeName = node.getName();
        String nodeType = node.getType();

        if (!hasValidName(nodeName)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "variables cannot be named '" +
                            node.getName() + "'"
            );
            isValid = false;
        }
        if (!typeExists(nodeType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + nodeType +
                            "' of declaration '" +
                            node.getName() + "' is undefined"
            );
            nodeType = "Object";
            isValid = false;
        }
        ASTNode lookedUpNode =
                (ASTNode) varSymbolTable.lookup(nodeName);
        if (varSymbolTable.peek(nodeName) != null
                || (lookedUpNode != null && !(lookedUpNode instanceof Field))
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "variable '" + node.getName() +
                            "' is already defined in method " +
                            methodName
            );
            isValid = false;
        }
        if (!typeConforms(rhsType, nodeType)) {
            if (isPrimitive(rhsType) || isPrimitive(nodeType)) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "expression type '" + rhsType +
                                "' of declaration '" + nodeName +
                                "' does not match declared type '"
                                + nodeType + "'"
                );
            } else {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "expression type '" + rhsType +
                                "' of declaration '" + nodeName +
                                "' does not conform to declared type '"
                                + nodeType + "'"
                );
            }
        }
        return isValid;
    }

    /**
     * Visit a declaration statement node
     *
     * @param node the declaration statement node
     * @return result of the visit
     */
    public Object visit(DeclStmt node) {

        boolean isValid = declStmtErrorCheck(node);
        if (isValid) {
            classTreeNode.getVarSymbolTable().add(node.getName(), node);
        }
        return node.getType();
    }

    /**
     * Visit an expression statement node
     *
     * @param node the expression statement node
     * @return result of the visit
     */
    public Object visit(ExprStmt node) {
        Expr expr = node.getExpr();
        /*
         *
         * THIS COULD BE REFACTORED
         *
         */
        if (!(expr instanceof DispatchExpr ||
                expr instanceof AssignExpr ||
                expr instanceof ArrayAssignExpr ||
                expr instanceof NewExpr ||
                expr instanceof UnaryDecrExpr ||
                expr instanceof UnaryIncrExpr)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "not a statement"
            );
        } else {
            expr.accept(this);
        }
        return null;
    }

    /**
     * Visit an if statement node
     *
     * @param node the if statement node
     * @return result of the visit
     */
    public Object visit(IfStmt node) {
        Expr predExpr = node.getPredExpr();
        predExpr.accept(this);
        if (!predExpr.getExprType().equals("boolean")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "predicate in if-statement " +
                            "does not have type boolean"
            );
        }
        classTreeNode.getVarSymbolTable().enterScope();
        classTreeNode.getMethodSymbolTable().enterScope();
        node.getThenStmt().accept(this);
        classTreeNode.getVarSymbolTable().exitScope();
        classTreeNode.getMethodSymbolTable().exitScope();
        classTreeNode.getVarSymbolTable().enterScope();
        classTreeNode.getMethodSymbolTable().enterScope();
        node.getElseStmt().accept(this);
        classTreeNode.getVarSymbolTable().exitScope();
        classTreeNode.getMethodSymbolTable().exitScope();
        return null;
    }

    /**
     * Visit a while statement node
     *
     * @param node the while statement node
     * @return result of the visit
     */
    public Object visit(WhileStmt node) {
        boolean wasInLoop = inLoop;
        inLoop = true;
        Expr predExpr = node.getPredExpr();
        if (predExpr != null) {
            predExpr.accept(this);
            if (!predExpr.getExprType().equals("boolean")) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "predicate in while-statement " +
                                "does not have type boolean"
                );
            }
        }
        node.getBodyStmt().accept(this);
        if (!wasInLoop) {
            inLoop = false;
        }
        return null;
    }


    /**
     * Visit a for statement node
     *
     * @param node the for statement node
     * @return result of the visit
     */
    public Object visit(ForStmt node) {
        boolean wasInLoop = inLoop;
        inLoop = true;
        Expr initExpr = node.getInitExpr();
        if (initExpr != null) {
            initExpr.accept(this);
        }
        Expr predExpr = node.getPredExpr();
        if (predExpr != null) {
            predExpr.accept(this);
            if (!predExpr.getExprType().equals("boolean")) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "predicate in for-statement " +
                                "does not have type boolean"
                );
            }
        }
        Expr updateExpr = node.getUpdateExpr();
        if (updateExpr != null) {
            updateExpr.accept(this);
        }
        classTreeNode.getVarSymbolTable().enterScope();
        classTreeNode.getMethodSymbolTable().enterScope();
        node.getBodyStmt().accept(this);
        classTreeNode.getVarSymbolTable().exitScope();
        classTreeNode.getMethodSymbolTable().exitScope();
        if (!wasInLoop) {
            inLoop = false;
        }
        return null;
    }

    /**
     * Visit a break statement node
     *
     * @param node the break statement node
     * @return result of the visit
     */
    public Object visit(BreakStmt node) {
        if (!inLoop) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "break statement is not inside a loop"
            );
        }
        return null;
    }

    /**
     * Visit a block statement node
     *
     * @param node the block statement node
     * @return result of the visit
     */
    public Object visit(BlockStmt node) {
        classTreeNode.getVarSymbolTable().enterScope();
        classTreeNode.getMethodSymbolTable().enterScope();
        node.getStmtList().accept(this);
        classTreeNode.getVarSymbolTable().exitScope();
        classTreeNode.getMethodSymbolTable().exitScope();
        return null;
    }

    /**
     * Visit a return statement node
     *
     * @param node the return statement node
     * @return result of the visit
     */
    public Object visit(ReturnStmt node) {
        Expr expr = node.getExpr();
        String nodeReturnType;
        if (expr != null) {
            nodeReturnType = (String) expr.accept(this);
            if(nodeReturnType.equals("void")){
                errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "cannot return an expression of type 'void' from a method"
                );
                nodeReturnType = "Object";
            } 

        } else {
            nodeReturnType = "void";
        }
        if ((isPrimitive(expectedMethodReturn) ||
                expectedMethodReturn.equals("void") ||
                !typeExists(expectedMethodReturn)
        ) && !expectedMethodReturn.equals(nodeReturnType)
        ) {
            if (!typeExists(expectedMethodReturn) &&
                    !expectedMethodReturn.equals("void")
            ) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "declared return type of method '" +
                                methodName + "' is '" + expectedMethodReturn +
                                "' but method body is not returning any expression"
                );
            } else {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "return type '" + nodeReturnType +
                                "' is not compatible with " +
                                "declared return type '" +
                                expectedMethodReturn +
                                "' in method '" + methodName + "'"
                );
            }
        } else if (!typeConforms(nodeReturnType, expectedMethodReturn)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "return type '" + nodeReturnType +
                            "' does not conform to " +
                            "declared return type '" +
                            expectedMethodReturn +
                            "' in method '" + methodName + "'"
            );
        }

        return null;
    }

    /**
     * Visit a list node of expressions
     *
     * @param node the expression list node
     * @return result of the visit
     */
    public Object visit(ExprList node) {
        for (Iterator<ASTNode> it = node.getIterator(); it.hasNext(); ) {
            ASTNode exprNode = it.next();
            if (!(exprNode instanceof Expr expr)) {
                throw new RuntimeException("ExprList had a non-expr");
            }
            expr.accept(this);
        }
        return null;
    }

    /**
     * Visit an expression node (should never be called)
     *
     * @param node the expression node
     * @return result of the visit
     */
    public Object visit(Expr node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a dispatch expression node
     *
     * @param node the dispatch expression node
     * @return The type of the return value as a string.
     */
    public Object visit(DispatchExpr node) {
        // Check the ref
        Expr refNode = node.getRefExpr();
        String refType = (String) refNode.accept(this);
        if (refType.equals("void") || isPrimitive(refType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "can't dispatch on a primitive or void type"
            );
            node.setExprType("Object");
            return node.getExprType();
        }

        // Check that the method is defined
        ClassTreeNode refClassNode = null;
        if (isArray(refType)) {
            refClassNode = classMap.get(getElementType(refType));
        } else {
            refClassNode = classMap.get(refType);
        }
        if (refClassNode == null) {
            if (isArray(refType)) {
                refClassNode = classMap.get("Object");
            }
            if (refClassNode == null) {
                // TODO undefined class
                return node.getExprType();
            }
        }
        String methodName = node.getMethodName();
        ASTNode methodNode = (ASTNode) refClassNode
                .getMethodSymbolTable()
                .lookup(methodName);
        if (!(methodNode instanceof Method method)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "dispatch to unknown method '" +
                            methodName + "'"
            );
            node.setExprType("Object");
            return node.getExprType();
        }

        ExprList actualList = node.getActualList();
        actualList.accept(this);
        FormalList formalList = method.getFormalList();
        Iterator<ASTNode> formalIt = formalList.getIterator();
        int i = 1;
        for (Iterator<ASTNode> it = actualList.getIterator(); it.hasNext(); ) {
            Expr parameter = (Expr) it.next();
            String parameterType = parameter.getExprType();
            if (!formalIt.hasNext()) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "number of actual parameters (" +
                                actualList.getSize() +
                                ") differs from number of formal parameters (" +
                                formalList.getSize() +
                                ") in dispatch to method '" +
                                methodName + "'"
                );
                node.setExprType("Object");
                return node.getExprType();
            }
            Formal formal = (Formal) formalIt.next();
            String formalType = formal.getType();
            if (!typeExists(parameterType) ||
                    !typeExists(formalType)
            ) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "actual parameter " + i +
                                " in the call to method " +
                                methodName + " is " +
                                parameterType +
                                " and cannot be used within an expression"
                );
                node.setExprType("Object");
                return node.getExprType();
            }

            if (!typeConforms(parameterType, formalType)) {
                if(isPrimitive(formalType) || isPrimitive(parameterType)){
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "actual parameter " + i +
                                    " with type '" + parameterType +
                                    "' does not match formal parameter " +
                                    i + " with declared type '" +
                                    formalType +
                                    "' in dispatch to method '" +
                                    methodName + "'"
                    );
                } else {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "actual parameter " + i +
                                    " with type '" + parameterType +
                                    "' does not conform to formal parameter " +
                                    i + " with declared type '" +
                                    formalType +
                                    "' in dispatch to method '" +
                                    methodName + "'"
                    );
                }
                
                node.setExprType("Object");
                return node.getExprType();
            }
            i++;
        }
        if (formalIt.hasNext()) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "TODO Wrong number of parameters"
            );
            node.setExprType("Object");
            return node.getExprType();
        }

        node.setExprType(method.getReturnType());
        return node.getExprType();
    }

    /**
     * Visit a new expression node
     *
     * @param node the new expression node
     * @return result of the visit
     */
    public Object visit(NewExpr node) {
        String nodeType = node.getType();
        if (isPrimitive(nodeType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + nodeType +
                            "' of new construction is primitive " +
                            "and cannot be constructed"
            );
            node.setExprType("Object");
        } else if (!isReferenceType(nodeType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + nodeType +
                            "' of new construction is undefined"
            );
            node.setExprType("Object");
        } else {
            node.setExprType(nodeType);
        }
        return node.getExprType();
    }

    /**
     * Visit a new array expression node
     *
     * @param node the new array expression node
     * @return result of the visit
     */
    public Object visit(NewArrayExpr node) {
        String type = node.getType();
        if (!typeExists(type)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "type '" + type +
                            "' of new construction is undefined"
            );
            node.setExprType("Object");
        } else {
            if (!isArray(type)) {
                type = type + "[]";
            }
            node.setExprType(type);

        }
        String sizeType = (String) node.getSize().accept(this);
        if (!sizeType.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "size in the " +
                            "array construction has type '" +
                            sizeType + "' rather than int"
            );
        }
        return node.getExprType();
    }

    /**
     * Visit an instanceof expression node
     *
     * @param node the instanceof expression node
     * @return result of the visit
     */
    public Object visit(InstanceofExpr node) {
        Expr expr = node.getExpr();
        String exprType = (String) expr.accept(this);
        String exprBase = getElementType(exprType);
        String rhsType = node.getType();
        String rhsBase = getElementType(rhsType);
        if (isPrimitive(exprType)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    expr.getLineNum(),
                    "the instanceof lefthand " +
                            "expression has type '" + exprType +
                            "', which is primitive and not an object type"
            );
        }
        if (isPrimitive(rhsType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the instanceof righthand type '" +
                            rhsType +
                            "' is primitive and not an object type"
            );
        }
        if(!isArray(rhsType) && !typeExists(rhsType)){
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the instanceof righthand type '" +
                            rhsType + "' is undefined"
            );
        }
        if (isArray(exprType) &&
                !isReferenceType(exprBase) &&
                !isPrimitive(exprBase)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the base type in the " +
                            "instanceof righthand array type '" +
                            exprBase + "' is undefined"
            );
        }
        if (isArray(rhsType) &&
                !typeExists(rhsBase) &&
                !isPrimitive(rhsBase)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the base type in the " +
                            "instanceof righthand array type '" +
                            rhsBase + "' is undefined"
            );
        }

        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a cast expression node
     *
     * @param node the cast expression node
     * @return result of the visit
     */
    public Object visit(CastExpr node) {
        String exprType = (String) node.getExpr().accept(this);
        String castType = node.getType();
        String base = getElementType(castType);

        if (!isArray(castType)) {
            base = castType;
        }
        if (!typeExists(castType)) {
            if (isArray(castType)) {
                node.setExprType("Object[]");
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "the base type in the target array type '" +
                                base + "' is undefined"
                );
            } else {
                node.setExprType("Object");
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "the target type '" +
                                base + "' is undefined"
                );
            }

        } else if (isPrimitive(castType)) {
            if (isArray(castType)) {
                node.setExprType("Object[]");
            } else {
                node.setExprType("Object");
            }
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the target type '" + base +
                            "' is primitive and not an object type"
            );
        } else {
            node.setExprType(castType);
            if (!exprType.equals("Object") &&
                    !castType.equals("Object") &&
                    isArray(exprType) != isArray(castType) ||
                    !isDownCast(exprType, castType) &&
                            !isDownCast(castType, exprType) &&
                            !castType.equals(exprType)

            ) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "inconvertible types ('" +
                                exprType + "'=>'" +
                                castType + "')"
                );
            }
        }
        if (isPrimitive(exprType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "expression in cast has type '" +
                            exprType +
                            "', which is primitive and can't be casted"
            );
        } else if (!typeExists(exprType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the instanceof righthand type '" +
                            exprType + "' is undefined"
            );
        }

        node.setUpCast(!isDownCast(exprType, castType));
        return node.getExprType();
    }

    /**
     * Visit an assignment expression node
     *
     * @param node the assignment expression node
     * @return result of the visit
     */
    public Object visit(AssignExpr node) {
        Expr expr = node.getExpr();
        String rhsType = (String) expr.accept(this);

        SymbolTable varSymbolTable = classTreeNode.getVarSymbolTable();
        String refName = node.getRefName();
        if (refName != null) {
            if (refName.equals("super")) {
                varSymbolTable =
                        classTreeNode.getParent().getVarSymbolTable();
            } else if (!refName.equals("this")) {
                if (node.getName().equals("length")) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "length field in array '" +
                                    refName + "': cannot be modified"
                    );
                } else {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "bad reference '" +
                                    refName + "': fields are " +
                                    "'protected' and can only be " +
                                    "accessed within the class or " +
                                    "subclass via 'this' or 'super'"
                    );
                }
                return rhsType;
            }
        }

        ASTNode lhs = (ASTNode) varSymbolTable.lookup(node.getName());
        String declType;
        if (lhs instanceof DeclStmt declStmt) {
            declType = declStmt.getType();
        } else if (lhs instanceof Field fieldStmt) {
            declType = fieldStmt.getType();
        } else if (lhs instanceof Formal formal) {
            declType = formal.getType();
        } else {
            throw new RuntimeException("Unhandled type");
        }
        node.setExprType(declType);

        if (isPrimitive(declType) && isReferenceType(rhsType) ||
                isPrimitive(rhsType) && isReferenceType(declType) ||
                isPrimitive(rhsType) && isPrimitive(declType) && !rhsType.equals(declType)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the lefthand type '" + declType +
                            "' and righthand type '" + rhsType +
                            "' are not compatible in assignment"
            );
        } else if (!typeConforms(declType, rhsType) ||
                !typeConforms(rhsType, declType)) {
            if (typeConforms(rhsType, declType)) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "the lefthand type '" + declType +
                                "' does not conform to the righthand type '" +
                                rhsType + "' in assignment"
                );
            } else {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "the righthand type '" + rhsType +
                                "' does not conform to the lefthand type '" +
                                declType + "' in assignment"
                );
            }
        }
        return rhsType;
    }

    /**
     * Visit an array assignment expression node
     *
     * @param node the array assignment expression node
     * @return result of the visit
     */
    public Object visit(ArrayAssignExpr node) {
        Expr indexExpr = node.getIndex();
        String indexType = (String) indexExpr.accept(this);
        if (!indexType.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "TODO index is not an int"
            );
        }
        String type = (String) node.getExpr().accept(this);

        ASTNode lhs = (ASTNode) classTreeNode
                .getVarSymbolTable()
                .lookup(node.getName());
        if (lhs != null) {
            String declType;
            if (lhs instanceof DeclStmt declStmt) {
                declType = getElementType(declStmt.getType());
            } else if (lhs instanceof Field field) {
                declType = getElementType(field.getType());
            } else if (lhs instanceof Formal formal) {
                declType = getElementType(formal.getType());
            } else {
                throw new RuntimeException("Unhandled type");
            }
            if (isPrimitive(declType) && isReferenceType(type) ||
                    isPrimitive(type) && isReferenceType(declType) ||
                    !typeConforms(type, declType)
            ) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "the lefthand type '" + declType +
                                "' and righthand type '" + type +
                                "' are not compatible in assignment"
                );
            }
        } else {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "variable '" + node.getName() +
                            "' in assignment is undeclared"
            );
        }
        node.setExprType(type);
        return type;
    }

    /**
     * Visit a binary expression node (should never be called)
     *
     * @param node the binary expression node
     * @return result of the visit
     */
    public Object visit(BinaryExpr node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a binary comparison expression equals or not equals node
     *
     * @param node the binary comparison expression node
     * @return result of the visit
     */
    private Object visitBinaryEqOrNeExpr(BinaryCompExpr node, String operation) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        /*
         * 
         * I don't think we need this either
         * 
         */
        // if (isPrimitive(lhsType) && isPrimitive(rhsType) &&
        //         !lhsType.equals(rhsType)
        // ) {
        //     errorHandler.register(
        //             errorHandler.SEMANT_ERROR,
        //             classTreeNode.getASTNode().getFilename(),
        //             node.getLineNum(),
        //             "TODO primitive type do not match"
        //     );
        // }
        if (!typeConforms(lhsType, rhsType) &&
                !typeConforms(rhsType, lhsType)
        ) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the lefthand type '" + 
                    lhsType + 
                    "' in the binary operation ('" +
                    operation +
                    "') does not match the righthand type '" + 
                    rhsType + "'"
            );
        }
        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a binary comparison equals expression node
     *
     * @param node the binary comparison equals expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompEqExpr node) {
        return visitBinaryEqOrNeExpr(node, "==");
    }

    /**
     * Visit a binary comparison not equals expression node
     *
     * @param node the binary comparison not equals expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompNeExpr node) {
        return visitBinaryEqOrNeExpr(node, "!=");
    }

    /**
     * Visit a binary comparison expression node
     *
     * @param node the binary comparison expression node
     * @return result of the visit
     */
    private Object visitBinaryCompExpr(BinaryCompExpr node, String operation) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the lefthand type '" + 
                    lhsType + 
                    "' in the binary operation ('" +
                    operation +
                    "') is incorrect; should have been: int"
            );
        }
        if(!rhsType.equals("int")){
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the righthand type '" + 
                    rhsType + 
                    "' in the binary operation ('" +
                    operation +
                    "') is incorrect; should have been: int"
            );
        }

        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a binary comparison less than expression node
     *
     * @param node the binary comparison less than expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompLtExpr node) {
        return visitBinaryCompExpr(node, "<");
    }

    /**
     * Visit a binary comparison less than or equal to expression node
     *
     * @param node the binary comparison less than or equal to
     *             expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompLeqExpr node) {
        return visitBinaryCompExpr(node, "<=");
    }

    /**
     * Visit a binary comparison greater than expression node
     *
     * @param node the binary comparison greater than expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompGtExpr node) {
        return visitBinaryCompExpr(node, ">");
    }

    /**
     * Visit a binary comparison greater than or equal to
     * expression node
     *
     * @param node the binary comparison greater to or equal to
     *             expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompGeqExpr node) {
        return visitBinaryCompExpr(node, ">=");
    }

    /**
     * Visit a binary arithmetic expression node
     *
     * @param node the binary arithmetic expression node
     * @return result of the visit
     */
    private Object visitBinaryArithExpr(BinaryArithExpr node, String operation) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the lefthand type '" + 
                    lhsType + 
                    "' in the binary operation ('" +
                    operation +
                    "') is incorrect; should have been: int"
            );
        }
        if(!rhsType.equals("int")){
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the righthand type '" + 
                    rhsType + 
                    "' in the binary operation ('" +
                    operation +
                    "') is incorrect; should have been: int"
            );
        }
        node.setExprType("int");
        return node.getExprType();
    }

    /**
     * Visit a binary arithmetic plus expression node
     *
     * @param node the binary arithmetic plus expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithPlusExpr node) {
        return visitBinaryArithExpr(node, "+");
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithMinusExpr node) {
        return visitBinaryArithExpr(node, "-");
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithTimesExpr node) {
        return visitBinaryArithExpr(node, "*");
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithDivideExpr node) {
        return visitBinaryArithExpr(node, "/");
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithModulusExpr node) {
        return visitBinaryArithExpr(node, "%");
    }

    /**
     * Visit a binary logical expression node
     *
     * @param node the binary logical expression node
     * @return result of the visit
     */
    private Object visitBinaryLogicExpr(BinaryLogicExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("boolean") || !rhsType.equals("boolean")) {
            // "TODO not sure on type; not explicit in slides"
            // Might show up in tests
            node.setExprType("boolean");
        }
        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a binary logical AND expression node
     *
     * @param node the binary logical AND expression node
     * @return result of the visit
     */
    public Object visit(BinaryLogicAndExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a binary logical OR expression node
     *
     * @param node the binary logical OR expression node
     * @return result of the visit
     */
    public Object visit(BinaryLogicOrExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a unary expression node
     *
     * @param node the unary expression node
     * @return result of the visit
     */
    public Object visit(UnaryExpr node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a unary negation expression node
     *
     * @param node the unary negation expression node
     * @return result of the visit
     */
    public Object visit(UnaryNegExpr node) {
        String type = (String) node.getExpr().accept(this);
        node.setExprType(type);
        if (!type.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the expression type '" +
                            type  + "' in the unary operation ('-') " +
                            "is incorrect; should have been: int"
            );
            /*
             * This is to stop an extra declaration statment error from printing
             * We could also just have this method always return "int"
             */
            return "int";
        }
        return type;
    }

    /**
     * Visit a unary NOT expression node
     *
     * @param node the unary NOT expression node
     * @return result of the visit
     */
    public Object visit(UnaryNotExpr node) {
        String type = (String) node.getExpr().accept(this);
        node.setExprType(type);
        if (!type.equals("boolean")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the expression type '" +
                            type  + "' in the unary operation ('!') " +
                            "is incorrect; should have been: boolean"
            );
            /*
             * This is to stop an extra declaration statment error from printing
             * We could also just have this method always return "boolean"
             */
            return "boolean";
        }
        return type;
    }

    /**
     * Visit a unary increment or decrement expression node
     *
     * @param node the unary increment expression node
     * @return result of the visit
     */
    public Object visitUnaryIncrOrDecrExpr(UnaryExpr node) {
        Expr expr = node.getExpr();
        String type = (String) expr.accept(this);
        node.setExprType(type);
        if (!(expr instanceof VarExpr) && !(expr instanceof ArrayExpr)) {
            throw new RuntimeException("TODO the expr type is not valid");
        }
        if (!type.equals("int")) {
            String exprOp = node.getOpName();
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "the expression type '" + type +
                            "' in the unary operation ('" + exprOp +
                            "') is incorrect; should have been: int"
            );
            /*
             * This is to stop an extra declaration statment error from printing
             * We could also just have this method always return "int"
             */
            return "int";
        }

        return type;
    }

    /**
     * Visit a unary increment expression node
     *
     * @param node the unary increment expression node
     * @return result of the visit
     */
    public Object visit(UnaryIncrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a unary decrement expression node
     *
     * @param node the unary decrement expression node
     * @return result of the visit
     */
    public Object visit(UnaryDecrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a variable expression node
     *
     * @param node the variable expression node
     * @return result of the visit
     */
    public Object visit(VarExpr node) {
        // TODO Handle when ref is non-null
        String varName = node.getName();
        switch (varName) {
            case "null" -> node.setExprType("null");
            case "this" -> node.setExprType(classTreeNode.getName());
            case "super" -> {
                ClassTreeNode parent = classTreeNode.getParent();
                if (parent == null) {
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            classTreeNode.getASTNode().getFilename(),
                            node.getLineNum(),
                            "TODO there is no super class"
                    );
                } else {
                    node.setExprType(parent.getName());
                }
            }
            default -> {
                boolean refIsArray = false;
                ASTNode ref = node.getRef();
                SymbolTable varSymbolTable = classTreeNode
                        .getVarSymbolTable();
                if (ref != null) {
                    String refType = (String) ref.accept(this);
                    refIsArray = isArray(refType);
                    if (!refIsArray) {
                        varSymbolTable = classMap
                                .get(refType)
                                .getVarSymbolTable();
                    }
                }
                if (!refIsArray) {
                    ASTNode var = (ASTNode) varSymbolTable
                            .lookup(varName);
                    if (!(var instanceof DeclStmt) &&
                            !(var instanceof Formal) &&
                            !(var instanceof Field) &&
                            !(var instanceof ArrayAssignExpr)
                    ) {
                        throw new RuntimeException("TODO syntax error?");
                    } else {
                        String type = switch (var) {
                            case DeclStmt declStmt ->
                                    declStmt.getType();
                            case Formal formal -> formal.getType();
                            case Field field -> field.getType();
                            case ArrayAssignExpr arrayAssignExpr ->
                                    arrayAssignExpr.getExprType();
                            default -> throw new RuntimeException(
                                    "Unhandled node"
                            );
                        };
                        node.setExprType(type);
                    }
                } else {
                    if (!varName.equals("length")) {
                        errorHandler.register(
                                errorHandler.SEMANT_ERROR,
                                classTreeNode.getASTNode().getFilename(),
                                node.getLineNum(),
                                "bad reference to '" +
                                        varName + "': " +
                                        "arrays do not have this field " +
                                        "(they only have a 'length' field)"
                        );
                        node.setExprType("Object");
                    } else {
                        node.setExprType("int");
                    }
                }
            }
        }


        return node.getExprType();
    }

    /**
     * Visit an array expression node
     *
     * @param node the array expression node
     * @return result of the visit
     */
    public Object visit(ArrayExpr node) {
        if (node.getRef() != null) {
            // TODO do not think this is right
            node.setExprType(
                    (String) node.getRef().accept(this)
            );
        } else {
            ASTNode var = (ASTNode) classTreeNode
                    .getVarSymbolTable()
                    .lookup(node.getName());
            String type;

            if (var instanceof DeclStmt expr) {
                type = expr.getType();
            } else if (var instanceof Field field) {
                type = field.getType();
            } else if (var instanceof Formal formal) {
                type = formal.getType();
            } else {
                throw new RuntimeException("TODO syntax error?");
            }
            if (!isArray(type)) {
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "TODO not a ArrayExpr"
                );
            }
            node.setExprType(getElementType(type));
        }

        String indexType = (String) node.getIndex().accept(this);
        if (!indexType.equals("int")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "TODO index is not an int"
            );
        }
        return node.getExprType();
    }

    /**
     * Visit a constant expression node (should never be called)
     *
     * @param node the constant expression node
     * @return result of the visit
     */
    public Object visit(ConstExpr node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit an int constant expression node
     *
     * @param node the int constant expression node
     * @return result of the visit
     */
    public Object visit(ConstIntExpr node) {
        node.setExprType("int");
        return node.getExprType();
    }

    /**
     * Visit a boolean constant expression node
     *
     * @param node the boolean constant expression node
     * @return result of the visit
     */
    public Object visit(ConstBooleanExpr node) {
        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a string constant expression node
     *
     * @param node the string constant expression node
     * @return result of the visit
     */
    public Object visit(ConstStringExpr node) {
        node.setExprType("String");
        return node.getExprType();
    }

}
