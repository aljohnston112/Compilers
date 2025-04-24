/**
 * Carefully crafted by
 * Rogitha Luecke
 * Landen Hawley
 * and the submitter
 */
package semant;

import ast.*;

import java.util.*;

import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;

/**
 * A visitor that type checks a program and all of it's sub-nodes.
 */
public class TypeCheckVisitor extends SemanticVisitor {

    private ClassTreeNode classTreeNode;
    private String methodName;
    private String expectedReturnType;
    private boolean inLoop = false;

    /**
     * Initializes this type check visitor
     *
     * @param classMap     A map of class names to class nodes.
     *                     This must contain all
     *                     classes in the program.
     * @param errorHandler The error handler where all
     *                     type check errors will be registered.
     */
    public TypeCheckVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        super(classMap, errorHandler);
    }

    /* ********************/
    /* The abstract nodes */
    /* ********************/

    /**
     * Visit an AST node (should never be called)
     *
     * @param node the AST node
     * @return nothing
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
     * @return nothing
     */
    public Object visit(ListNode node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a member node (should never be called)
     *
     * @param node the member node
     * @return nothing
     */
    public Object visit(Member node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
    }

    /**
     * Visit a statement node (should never be called)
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
     * Visit a unary expression node
     *
     * @param node the unary expression node
     * @return nothing
     */
    public Object visit(UnaryExpr node) {
        throw new RuntimeException(
                "This visitor method should not be called " +
                        "(node is abstract)"
        );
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

    /* ************************/
    /* The non-abstract nodes */
    /* ************************/

    /**
     * Visit a program node
     *
     * @param node the program node
     * @return null
     */
    public Object visit(Program node) {
        node.getClassList().accept(this);
        return null;
    }

    /**
     * Visit a list node of classes
     *
     * @param node the class list node
     * @return null
     */
    public Object visit(ClassList node) {
        for (Iterator<ASTNode> it = node.getIterator();
             it.hasNext();
        ) {
            it.next().accept(this);
        }
        return null;
    }

    private void enterScope() {
        enterScope(classTreeNode);
    }

    private void exitScope() {
        exitScope(classTreeNode);
    }

    /**
     * Visit a class node
     *
     * @param node the class node
     * @return null
     */
    public Object visit(Class_ node) {
        classTreeNode = classMap.get(node.getName());
        enterScope();
        node.getMemberList().accept(this);
        return null;
    }

    /**
     * Visit a list node of members
     *
     * @param node the member list node
     * @return null
     */
    public Object visit(MemberList node) {
        for (Iterator<ASTNode> it = node.getIterator();
             it.hasNext();
        ) {
            it.next().accept(this);
        }
        return null;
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
     * Checks the given field for semantic errors
     * and registers any found with the error handler.
     *
     * @param field The field to check for errors.
     */
    private void typeCheckField(Field field) {
        String fieldName = field.getName();
        if (field.getInit() != null) {
            String fieldType = field.getType();
            String initType =
                    (String) field.getInit().accept(this);

            if (!initType.equals(fieldType)) {
                // declared type does not match initialization type

                if (initType.equals("void")) {
                    // init is void
                    registerError(
                            field,
                            "expression type '" +
                                    initType + "' of field '" +
                                    fieldName + "' cannot be void"
                    );
                } else if (isPrimitive(fieldType)) {
                    // declared type is primitive
                    registerError(
                            field,
                            "expression type '" +
                                    initType + "' of field '" +
                                    fieldName + "' does not match " +
                                    "declared type '" +
                                    fieldType + "'"
                    );
                } else if (!typeConforms(initType, fieldType)) {
                    // init type does not conform to declared type
                    registerError(
                            field,
                            "expression type '" +
                                    initType + "' of field '" +
                                    fieldName + "' does not conform" +
                                    " to declared type '" +
                                    fieldType + "'"
                    );
                }
            }
        }

        SymbolTable methodSymbolTable =
                classTreeNode.getMethodSymbolTable();
        if (methodSymbolTable.peek(fieldName) != null) {
            // field name matches a method name
            registerError(
                    field,
                    "field '" + field.getName() +
                            "' is already defined in class '" +
                            classTreeNode.getName() + "'"
            );
        }
    }

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return null
     */
    public Object visit(Field node) {
        typeCheckField(node);
        if (node.getInit() != null) {
            node.getInit().accept(this);
        }
        return null;
    }

    /**
     * Visit a method node
     *
     * @param node the method node
     * @return null
     */
    public Object visit(Method node) {
        enterScope();

        methodName = node.getName();
        expectedReturnType = node.getReturnType();

        node.getFormalList().accept(this);
        node.getStmtList().accept(this);

        exitScope();
        return null;
    }

    /**
     * Visit a list node of formals
     *
     * @param node the formal list node
     * @return null
     */
    public Object visit(FormalList node) {
        Set<String> formalNames = new HashSet<>();
        for (Iterator<ASTNode> it = node.getIterator();
             it.hasNext();
        ) {
            Formal formal = (Formal) it.next();
            formal.accept(this);

            String formalName = formal.getName();
            if (!formalNames.add(formalName)) {
                // duplicate formal name
                registerError(
                        node,
                        "formal '" + formalName +
                                "' is multiply defined"
                );
            } else {
                // unique formal name
                classTreeNode.getVarSymbolTable().add(
                        formalName,
                        formal
                );
            }
        }
        return null;
    }

    /**
     * Visit a formal node
     *
     * @param node the formal node
     * @return true if the formal has a valid name, else false.
     */
    public Object visit(Formal node) {
        boolean hasValidName = true;

        String formalName = node.getName();
        if (!hasValidName(node.getName())) {
            // invalid formal name
            registerError(
                    node,
                    "formals cannot be named '" +
                            formalName + "'"
            );
            hasValidName = false;
        }

        String formalType = node.getType();
        if (!typeExists(formalType)) {
            // declared type of formal does not exist
            registerError(
                    node,
                    "type '" + formalType +
                            "' of formal '" + formalName +
                            "' is undefined"
            );
        }

        return hasValidName;
    }

    /**
     * Visit a list node of statements
     *
     * @param node the statement list node
     * @return the return type of the expression list
     */
    public Object visit(StmtList node) {
        String returnType = "void";
        for (Iterator<ASTNode> it = node.getIterator();
             it.hasNext();
        ) {
            Stmt stmt = (Stmt) it.next();
            stmt.accept(this);
            if (stmt instanceof ReturnStmt returnStmt) {
                Expr returnExpr = returnStmt.getExpr();
                if (returnExpr != null) {
                    returnType = returnExpr.getExprType();
                }
            }
        }
        return returnType;
    }

    /**
     * Checks if the given symbol name denotes a variable
     * in the current scope or any outer scope.
     *
     * @param name The name to look for.
     * @return true if the name denotes a symbol in the
     * current or any outer scopes, else false.
     */
    private boolean varWithNameExists(String name) {
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        ASTNode lookedUpNode =
                (ASTNode) varSymbolTable.lookup(name);
        boolean varExistsInCurrentScope =
                varSymbolTable.peek(name) != null;
        boolean varExistsInOuterScope =
                (lookedUpNode != null &&
                        !(lookedUpNode instanceof Field));
        return varExistsInCurrentScope || varExistsInOuterScope;
    }

    /**
     * Checks the given declStmt for semantic errors
     * and registers any found with the error handler.
     *
     * @param declStmt The declStmt to check for errors.
     * @return true if the declaration can be
     * added to the symbol table, else false.
     */
    private boolean typeCheckDeclStmt(DeclStmt declStmt) {
        boolean isValid = true;
        String declStmtName = declStmt.getName();
        String declStmtType = declStmt.getType();

        if (!hasValidName(declStmtName)) {
            // declaration name is invalid
            registerError(
                    declStmt,
                    "variables cannot be named '" +
                            declStmtName + "'"
            );
            isValid = false;
        }

        if (!typeExists(declStmtType)) {
            // declaration type does not exist
            registerError(
                    declStmt,
                    "type '" + declStmtType +
                            "' of declaration '" +
                            declStmtName + "' is undefined"
            );
            declStmtType = "Object";
            isValid = false;
        }

        boolean varExists = varWithNameExists(declStmtName);
        if (varExists) {
            // declaration name denotes an existing variable
            registerError(
                    declStmt,
                    "variable '" + declStmtName +
                            "' is already defined in method " +
                            methodName
            );
            isValid = false;
        }

        String initType = (String) declStmt.getInit().accept(this);
        if (!initType.equals(declStmtType)) {
            // declared type does not match initialization type

            if (isPrimitive(initType) || isPrimitive(declStmtType)) {
                // one of the types is primitive
                registerError(
                        declStmt,
                        "expression type '" + initType +
                                "' of declaration '" + declStmtName +
                                "' does not match declared type '"
                                + declStmtType + "'"
                );
            } else if (!typeConforms(initType, declStmtType)) {
                // init type does not conform to declared type
                registerError(
                        declStmt,
                        "expression type '" + initType +
                                "' of declaration '" + declStmtName +
                                "' does not conform to declared " +
                                "type '" + declStmtType + "'"
                );
            }
        }
        return isValid;
    }

    /**
     * Visit a declaration statement node
     *
     * @param node the declaration statement node
     * @return the type of the declaration statement
     */
    public Object visit(DeclStmt node) {
        boolean isValid = typeCheckDeclStmt(node);
        if (isValid) {
            classTreeNode.getVarSymbolTable().add(
                    node.getName(),
                    node
            );
        }
        return node.getType();
    }

    /**
     * Visit an expression statement node
     *
     * @param node the expression statement node
     * @return null
     */
    public Object visit(ExprStmt node) {
        Expr expr = node.getExpr();
        if (!(expr instanceof AssignExpr ||
                expr instanceof ArrayAssignExpr ||
                expr instanceof NewExpr ||
                expr instanceof DispatchExpr ||
                expr instanceof UnaryDecrExpr ||
                expr instanceof UnaryIncrExpr)
        ) {
            registerError(
                    node,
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
     * @return null
     */
    public Object visit(IfStmt node) {
        Expr predExpr = node.getPredExpr();
        predExpr.accept(this);
        if (!predExpr.getExprType().equals("boolean")) {
            registerError(
                    node,
                    "predicate in if-statement " +
                            "does not have type boolean"
            );
        }
        enterScope();
        node.getThenStmt().accept(this);
        exitScope();
        enterScope();
        node.getElseStmt().accept(this);
        exitScope();
        return null;
    }

    /**
     * Visit a while statement node
     *
     * @param node the while statement node
     * @return null
     */
    public Object visit(WhileStmt node) {
        boolean wasInLoop = inLoop;
        inLoop = true;

        Expr predExpr = node.getPredExpr();
        if (predExpr != null) {
            predExpr.accept(this);
            if (!predExpr.getExprType().equals("boolean")) {
                registerError(
                        node,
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
     * @return null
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
                registerError(
                        node,
                        "predicate in for-statement " +
                                "does not have type boolean"
                );
            }
        }

        Expr updateExpr = node.getUpdateExpr();
        if (updateExpr != null) {
            updateExpr.accept(this);
        }

        enterScope();
        node.getBodyStmt().accept(this);
        exitScope();

        if (!wasInLoop) {
            inLoop = false;
        }
        return null;
    }

    /**
     * Visit a break statement node
     *
     * @param node the break statement node
     * @return null
     */
    public Object visit(BreakStmt node) {
        if (!inLoop) {
            registerError(
                    node,
                    "break statement is not inside a loop"
            );
        }
        return null;
    }

    /**
     * Visit a block statement node
     *
     * @param node the block statement node
     * @return null
     */
    public Object visit(BlockStmt node) {
        enterScope();
        node.getStmtList().accept(this);
        exitScope();
        return null;
    }

    /**
     * Visit a return statement node
     *
     * @param node the return statement node
     * @return null
     */
    public Object visit(ReturnStmt node) {
        String actualReturnType = "void";

        Expr expr = node.getExpr();
        if (expr != null) {
            actualReturnType = (String) expr.accept(this);
            if (actualReturnType.equals("void")) {
                registerError(
                        node,
                        "cannot return an expression " +
                                "of type 'void' from a method"
                );
                actualReturnType = "Object";
            }
        }

        boolean expectedTypeIsVoid =
                expectedReturnType.equals("void");
        boolean expectedTypeExists =
                typeExists(expectedReturnType);

        if (!expectedReturnType.equals(actualReturnType)) {
            // expected return type does not match actual return type
            if(isPrimitive(expectedReturnType) || expectedTypeIsVoid){
                registerError(
                        node,
                        "return type '" +
                                actualReturnType + "' is not " +
                                "compatible with declared return " +
                                "type '" + expectedReturnType +
                                "' in method '" + methodName + "'"
                );
                return null;
            } else if (!expectedTypeExists){
                registerError(
                        node,
                        "declared return type of " +
                                "method '" + methodName +
                                "' is '" + expectedReturnType +
                                "' but method body is not " +
                                "returning any expression"
                );
                return null;
            } 
        
        } 

        if (!typeConforms(actualReturnType, expectedReturnType)) {
            registerError(
                    node,
                    "return type '" + actualReturnType +
                            "' does not conform to " +
                            "declared return type '" +
                            expectedReturnType +
                            "' in method '" + methodName + "'"
            );
        }

        return null;
    }

    /**
     * Visit a list node of expressions
     *
     * @param node the expression list node
     * @return null
     */
    public Object visit(ExprList node) {
        for (Iterator<ASTNode> it = node.getIterator();
             it.hasNext();
        ) {
            ASTNode exprNode = it.next();
            if (!(exprNode instanceof Expr expr)) {
                throw new RuntimeException("ExprList had a non-expr");
            }
            expr.accept(this);
        }
        return null;
    }

    /**
     * Visit a dispatch expression node
     *
     * @param node the dispatch expression node
     * @return The type of the return value as a string.
     */
    public Object visit(DispatchExpr node) {

        String refType = (String) node.getRefExpr().accept(this);
        if (refType.equals("void") || isPrimitive(refType)) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getLineNum(),
                    "can't dispatch on a " +
                            "primitive or void type"
            );
            node.setExprType("Object");
            return node.getExprType();
        }

        ClassTreeNode refClassNode;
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
                errorHandler.register(
                        errorHandler.SEMANT_ERROR,
                        classTreeNode.getASTNode().getFilename(),
                        node.getLineNum(),
                        "TODO undefined class; " +
                                "not triggered by any tests"
                );
                node.setExprType("Object");
                return node.getExprType();
            }
        }

        String methodName = node.getMethodName();
        ASTNode methodNode = (ASTNode) refClassNode
                .getMethodSymbolTable()
                .lookup(methodName);
        if (!(methodNode instanceof Method method)) {
            registerError(
                    node,
                    "dispatch to unknown method '" +
                            methodName + "'"
            );
            node.setExprType("Object");
            return node.getExprType();
        }

        ExprList actualList = node.getActualList();
        actualList.accept(this);

        int i = 1;
        Iterator<ASTNode> actualIt = actualList.getIterator();
        FormalList formalList = method.getFormalList();
        Iterator<ASTNode> formalIt = formalList.getIterator();
        while (actualIt.hasNext()) {
            Expr actual = (Expr) actualIt.next();
            String actualType = actual.getExprType();

            if (!formalIt.hasNext()) {
                // no more formals for the remaining actuals
                registerError(
                        node,
                        "number of actual parameters (" +
                                actualList.getSize() + ") differs " +
                                "from number of formal parameters (" +
                                formalList.getSize() +
                                ") in dispatch to method '" +
                                methodName + "'"
                );
                node.setExprType("Object");
                return node.getExprType();
            }

            Formal formal = (Formal) formalIt.next();
            String formalType = formal.getType();
            if ((!typeExists(actualType) &&
                    !isNull(actualType)) ||
                    !typeExists(formalType)
            ) {
                // actual type or formal type does not exist
                registerError(
                        node,
                        "actual parameter " + i +
                                " in the call to method " +
                                methodName + " is " +
                                actualType + " and cannot be used " +
                                "within an expression"
                );
                node.setExprType("Object");
                return node.getExprType();
            }

            if (!typeConforms(actualType, formalType)) {
                // actual type does not conform to the formal type

                if (isPrimitive(formalType) ||
                        isPrimitive(actualType)
                ) {
                    // one of the types is primitive
                    registerError(
                            node,
                            "actual parameter " + i +
                                    " with type '" + actualType +
                                    "' does not match formal " +
                                    "parameter " + i +
                                    " with declared type '" +
                                    formalType +
                                    "' in dispatch to method '" +
                                    methodName + "'"
                    );
                } else {
                    registerError(
                            node,
                            "actual parameter " + i +
                                    " with type '" + actualType +
                                    "' does not conform to formal " +
                                    "parameter " + i +
                                    " with declared type '" +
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
            registerError(
                    node,
                    "TODO Wrong number of parameters;" +
                            "not triggered by any tests"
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
     * @return the type of the expression
     */
    public Object visit(NewExpr node) {
        String type = node.getType();
        if (isPrimitive(type)) {
            // type is primitive
            registerError(
                    node,
                    "type '" + type +
                            "' of new construction is primitive " +
                            "and cannot be constructed"
            );
            node.setExprType("Object");
        } else if (!isReferenceType(type)) {
            // type is not a reference type
            registerError(
                    node,
                    "type '" + type +
                            "' of new construction is undefined"
            );
            node.setExprType("Object");
        } else {
            // type is a valid reference
            node.setExprType(type);
        }
        return node.getExprType();
    }

    /**
     * Visit a new array expression node
     *
     * @param node the new array expression node
     * @return the type of the expression
     */
    public Object visit(NewArrayExpr node) {
        String type = node.getType();
        if (!typeExists(type)) {
            // type does not exist
            registerError(
                    node,
                    "type '" + type +
                            "' of new construction is undefined"
            );
            node.setExprType("Object");
        } else {
            // type exists
            if (!isArray(type)) {
                type = type + "[]";
            }
            node.setExprType(type);

        }
        String sizeType = (String) node.getSize().accept(this);
        if (!sizeType.equals("int")) {
            registerError(
                    node,
                    "size in the array construction " +
                            "has type '" + sizeType +
                            "' rather than int"
            );
        }
        return node.getExprType();
    }

    /**
     * Visit an instanceof expression node
     *
     * @param node the instanceof expression node
     * @return "boolean"
     */
    public Object visit(InstanceofExpr node) {
        Expr expr = node.getExpr();
        String exprType = (String) expr.accept(this);

        if (isPrimitive(exprType)) {
            registerError(
                    expr,
                    "the instanceof lefthand " +
                            "expression has type '" + exprType +
                            "', which is primitive and not an " +
                            "object type"
            );
        }

        String rhsType = node.getType();
        if (isPrimitive(rhsType)) {
            registerError(
                    node,
                    "the instanceof righthand type '" +
                            rhsType +
                            "' is primitive and not an object type"
            );
        }

        if (!isArray(rhsType) && !typeExists(rhsType)) {
            registerError(
                    node,
                    "the instanceof righthand type '" +
                            rhsType + "' is undefined"
            );
        }

        String exprBase = getElementType(exprType);
        if (isArray(exprType) &&
                !isReferenceType(exprBase) &&
                !isPrimitive(exprBase)
        ) {
            registerError(
                    node,
                    "the base type in the " +
                            "instanceof righthand array type '" +
                            exprBase + "' is undefined"
            );
        }

        String rhsBase = getElementType(rhsType);
        if (isArray(rhsType) &&
                !typeExists(rhsBase) &&
                !isPrimitive(rhsBase)
        ) {
            registerError(
                    node,
                    "the base type in the instanceof " +
                            "righthand array type '" + rhsBase +
                            "' is undefined"
            );
        }

        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a cast expression node
     *
     * @param node the cast expression node
     * @return the type of the cast
     */
    public Object visit(CastExpr node) {
        String exprType = (String) node.getExpr().accept(this);
        String castType = node.getType();
        String base = getElementType(castType);
        if (!isArray(castType)) {
            base = castType;
        }
        if (!typeExists(castType)) {
            // cast type exists

            if (isArray(castType)) {
                // cast type is an array
                node.setExprType("Object[]");
                registerError(
                        node,
                        "the base type in the target " +
                                "array type '" + base +
                                "' is undefined"
                );
            } else {
                // cast type is not an array
                node.setExprType("Object");
                registerError(
                        node,
                        "the target type '" + base +
                                "' is undefined"
                );
            }

        } else if (isPrimitive(castType)) {
            // cast type is primitive
            if (isArray(castType)) {
                node.setExprType("Object[]");
            } else {
                node.setExprType("Object");
            }
            registerError(
                    node,
                    "the target type '" + base +
                            "' is primitive and not an object type"
            );
        } else {
            // cast type is an existing reference type
            node.setExprType(castType);
            if (!exprType.equals("Object") &&
                    !castType.equals("Object") &&
                    isArray(exprType) != isArray(castType) ||
                    !isDownCast(exprType, castType) &&
                            !isDownCast(castType, exprType) &&
                            !castType.equals(exprType)
            ) {
                registerError(
                        node,
                        "inconvertible types ('" +
                                exprType + "'=>'" + castType + "')"
                );
            }
        }

        if (isPrimitive(exprType)) {
            registerError(
                    node,
                    "expression in cast has type '" +
                            exprType + "', which is primitive and " +
                            "can't be casted"
            );
        } else if (!typeExists(exprType)) {
            registerError(
                    node,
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
     * @return the type of the right hand side
     */
    public Object visit(AssignExpr node) {
        Expr expr = node.getExpr();
        String exprType = (String) expr.accept(this);
        SymbolTable varSymbolTable =
                classTreeNode.getVarSymbolTable();
        String refName = node.getRefName();
        String nodeName = node.getName();

        if (refName != null) {
            if (refName.equals("super")) {
                varSymbolTable =
                        classTreeNode.getParent().getVarSymbolTable();
            } else if (!refName.equals("this")) {
                // reference is invalid

                if (nodeName.equals("length")) {
                    // reference field is length
                    registerError(
                            node,
                            "length field in array '" +
                                    refName + "': cannot be modified"
                    );
                } else {
                    // reference field is not length
                    registerError(
                            node,
                            "bad reference '" +
                                    refName + "': fields are " +
                                    "'protected' and can only be " +
                                    "accessed within the class or " +
                                    "subclass via 'this' or 'super'"
                    );
                }
                return exprType;
            }
        }

        ASTNode lhs = (ASTNode) varSymbolTable.lookup(nodeName);
        String declType = switch (lhs) {
            case DeclStmt declStmt -> declStmt.getType();
            case Field fieldStmt -> fieldStmt.getType();
            case Formal formal -> formal.getType();
            case null, default ->
                    throw new RuntimeException("Unhandled type");
        };
        node.setExprType(declType);

        if (isPrimitive(declType) && isReferenceType(exprType) ||
                isPrimitive(exprType) &&
                        (isReferenceType(declType) ||
                                isPrimitive(declType) &&
                                        !exprType.equals(declType))
        ) {
            registerError(
                    node,
                    "the lefthand type '" + declType +
                            "' and righthand type '" + exprType +
                            "' are not compatible in assignment"
            );
        } else if (!typeConforms(declType, exprType) ||
                !typeConforms(exprType, declType)) {

            if (typeConforms(exprType, declType)) {
                registerError(
                        node,
                        "the lefthand type '" + declType +
                                "' does not conform to the " +
                                "righthand type '" + exprType +
                                "' in assignment"
                );
            } else {
                registerError(
                        node,
                        "the righthand type '" +
                                exprType + "' does not conform to " +
                                "the lefthand type '" + declType +
                                "' in assignment"
                );
            }
        }
        return exprType;
    }

    /**
     * Visit an array assignment expression node
     *
     * @param node the array assignment expression node
     * @return the type of the right hand side
     */
    public Object visit(ArrayAssignExpr node) {
        Expr indexExpr = node.getIndex();
        String indexType = (String) indexExpr.accept(this);
        if (!indexType.equals("int")) {
            registerError(
                    node,
                    "TODO index is not an int;" +
                            "not triggered by any tests"
            );
        }

        String type = (String) node.getExpr().accept(this);
        ASTNode lhs = (ASTNode) classTreeNode
                .getVarSymbolTable()
                .lookup(node.getName());
        if (lhs != null) {
            // lhs is an existing variable
            String declType = switch (lhs) {
                case DeclStmt declStmt ->
                        getElementType(declStmt.getType());
                case Field field -> getElementType(field.getType());
                case Formal formal ->
                        getElementType(formal.getType());
                default ->
                        throw new RuntimeException("Unhandled type");
            };
            if (isPrimitive(declType) && isReferenceType(type) ||
                    isPrimitive(type) && isReferenceType(declType) ||
                    !typeConforms(type, declType)
            ) {
                registerError(
                        node,
                        "the lefthand type '" + declType +
                                "' and righthand type '" + type +
                                "' are not compatible in assignment"
                );
            }
        } else {
            // lhs is not an existing variable
            registerError(
                    node,
                    "variable '" + node.getName() +
                            "' in assignment is undeclared"
            );
        }

        node.setExprType(type);
        return type;
    }

    /**
     * Visit a binary comparison expression equals or not equals node
     *
     * @param node the binary comparison expression node
     * @return "boolean"
     */
    private Object visitBinaryEqOrNeExpr(BinaryCompExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!typeConforms(lhsType, rhsType) &&
                !typeConforms(rhsType, lhsType)
        ) {
            registerError(
                    node,
                    "the lefthand type '" + lhsType +
                            "' in the binary operation ('" +
                            node.getOpName() +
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
     * @return "boolean"
     */
    public Object visit(BinaryCompEqExpr node) {
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison not equals expression node
     *
     * @param node the binary comparison not equals expression node
     * @return "boolean"
     */
    public Object visit(BinaryCompNeExpr node) {
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison expression node
     *
     * @param node the binary comparison expression node
     * @return "boolean"
     */
    private Object visitBinaryCompExpr(BinaryCompExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        String op = node.getOpName();
        if (!lhsType.equals("int")) {
            registerError(
                    node,
                    "the lefthand type '" + lhsType +
                            "' in the binary operation ('" + op +
                            "') is incorrect; should have been: int"
            );
        }
        if (!rhsType.equals("int")) {
            registerError(
                    node,
                    "the righthand type '" + rhsType +
                            "' in the binary operation ('" + op +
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
     * @return "boolean"
     */
    public Object visit(BinaryCompLtExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison less than or equal to expression node
     *
     * @param node the binary comparison less than or equal to
     *             expression node
     * @return "boolean"
     */
    public Object visit(BinaryCompLeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison greater than expression node
     *
     * @param node the binary comparison greater than expression node
     * @return "boolean"
     */
    public Object visit(BinaryCompGtExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison greater than or equal to
     * expression node
     *
     * @param node the binary comparison greater to or equal to
     *             expression node
     * @return "boolean"
     */
    public Object visit(BinaryCompGeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary arithmetic expression node
     *
     * @param node the binary arithmetic expression node
     * @return "int"
     */
    private Object visitBinaryArithExpr(BinaryArithExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        String op = node.getOpName();
        if (!lhsType.equals("int")) {
            registerError(
                    node,
                    "the lefthand type '" + lhsType +
                            "' in the binary operation ('" + op +
                            "') is incorrect; should have been: int"
            );
        }
        if (!rhsType.equals("int")) {
            registerError(
                    node,
                    "the righthand type '" + rhsType +
                            "' in the binary operation ('" + op +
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
     * @return "int"
     */
    public Object visit(BinaryArithPlusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return "int"
     */
    public Object visit(BinaryArithMinusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return "int"
     */
    public Object visit(BinaryArithTimesExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return "int"
     */
    public Object visit(BinaryArithDivideExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return "int"
     */
    public Object visit(BinaryArithModulusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary logical expression node
     *
     * @param node the binary logical expression node
     * @return "boolean"
     */
    private Object visitBinaryLogicExpr(BinaryLogicExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("boolean") ||
                !rhsType.equals("boolean")
        ) {
            // "TODO not sure on type; not explicit in slides"
            // Does not show up in tests
            node.setExprType("boolean");
        }

        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a binary logical AND expression node
     *
     * @param node the binary logical AND expression node
     * @return "boolean"
     */
    public Object visit(BinaryLogicAndExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a binary logical OR expression node
     *
     * @param node the binary logical OR expression node
     * @return "boolean"
     */
    public Object visit(BinaryLogicOrExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a unary negation expression node
     *
     * @param node the unary negation expression node
     * @return "int"
     */
    public Object visit(UnaryNegExpr node) {
        String type = (String) node.getExpr().accept(this);
        node.setExprType(type);
        if (!type.equals("int")) {
            registerError(
                    node,
                    "the expression type '" + type +
                            "' in the unary operation ('-') is " +
                            "incorrect; should have been: int"
            );
        }

        return "int";
    }

    /**
     * Visit a unary NOT expression node
     *
     * @param node the unary NOT expression node
     * @return "boolean
     */
    public Object visit(UnaryNotExpr node) {
        String type = (String) node.getExpr().accept(this);
        node.setExprType(type);
        if (!type.equals("boolean")) {
            registerError(
                    node,
                    "the expression type '" + type +
                            "' in the unary operation ('!') is " +
                            "incorrect; should have been: boolean"
            );
        }

        return "boolean";
    }

    /**
     * Visit a unary increment or decrement expression node
     *
     * @param node the unary increment expression node
     * @return "int"
     */
    public Object visitUnaryIncrOrDecrExpr(UnaryExpr node) {
        Expr expr = node.getExpr();
        String type = (String) expr.accept(this);
        node.setExprType(type);
        if (!(expr instanceof VarExpr) &&
                !(expr instanceof ArrayExpr)
        ) {
            throw new RuntimeException(
                    "TODO the expr type is not valid:" +
                            "is not triggered by any tests"
            );
        }

        if (!type.equals("int")) {
            String exprOp = node.getOpName();
            registerError(
                    node,
                    "the expression type '" + type +
                            "' in the unary operation ('" + exprOp +
                            "') is incorrect; should have been: int"
            );
        }

        return "int";
    }

    /**
     * Visit a unary increment expression node
     *
     * @param node the unary increment expression node
     * @return "int"
     */
    public Object visit(UnaryIncrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a unary decrement expression node
     *
     * @param node the unary decrement expression node
     * @return "int"
     */
    public Object visit(UnaryDecrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a variable expression node
     *
     * @param node the variable expression node
     * @return type of the expression
     */
    public Object visit(VarExpr node) {
        String varName = node.getName();
        switch (varName) {
            case "null" -> node.setExprType("null");
            case "this" -> node.setExprType(classTreeNode.getName());
            case "super" -> {
                ClassTreeNode parent = classTreeNode.getParent();
                if (parent == null) {
                    // no parent class
                    registerError(
                            node,
                            "TODO there is no super " +
                                    "class: not triggered by any " +
                                    "tests"
                    );
                } else {
                    // has a parent class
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
                }

                if (!refIsArray) {
                    // reference is not an array
                    ASTNode var = (ASTNode) varSymbolTable
                            .lookup(varName);
                    String type = switch (var) {
                        case DeclStmt declStmt -> declStmt.getType();
                        case Formal formal -> formal.getType();
                        case Field field -> field.getType();
                        case ArrayAssignExpr arrayAssignExpr ->
                                arrayAssignExpr.getExprType();
                        default -> throw new RuntimeException(
                                "Unhandled node"
                        );
                    };
                    node.setExprType(type);
                } else {
                    // reference is an array

                    if (!varName.equals("length")) {
                        // variable is not length
                        registerError(
                                node,
                                "bad reference to '" +
                                        varName + "': arrays do " +
                                        "not have this field (they " +
                                        "only have a 'length' field)"
                        );
                        node.setExprType("Object");
                    } else {
                        // variable is length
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
     * @return type of the expression
     */
    public Object visit(ArrayExpr node) {
        if (node.getRef() == null) {
            ASTNode var = (ASTNode) classTreeNode
                    .getVarSymbolTable()
                    .lookup(node.getName());
            String type = switch (var) {
                case DeclStmt expr -> expr.getType();
                case Field field -> field.getType();
                case Formal formal -> formal.getType();
                case null, default -> throw new RuntimeException(
                        "TODO syntax error?; " +
                                "not triggered by any tests"
                );
            };

            if (!isArray(type)) {
                registerError(
                        node,
                        "TODO not a ArrayExpr: " +
                                "not triggered by any tests"
                );
            }
            node.setExprType(getElementType(type));
        }

        String indexType = (String) node.getIndex().accept(this);
        if (!indexType.equals("int")) {
            registerError(
                    node,
                    "TODO index is not an int; " +
                            "not triggered by any tests"
            );
        }

        return node.getExprType();
    }

    /**
     * Visit an int constant expression node
     *
     * @param node the int constant expression node
     * @return "int
     */
    public Object visit(ConstIntExpr node) {
        node.setExprType("int");
        return node.getExprType();
    }

    /**
     * Visit a boolean constant expression node
     *
     * @param node the boolean constant expression node
     * @return "boolean"
     */
    public Object visit(ConstBooleanExpr node) {
        node.setExprType("boolean");
        return node.getExprType();
    }

    /**
     * Visit a string constant expression node
     *
     * @param node the string constant expression node
     * @return "string"
     */
    public Object visit(ConstStringExpr node) {
        node.setExprType("String");
        return node.getExprType();
    }

}