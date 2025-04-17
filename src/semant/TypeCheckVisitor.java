package semant;

import ast.*;
import util.ClassTreeNode;
import util.ErrorHandler;
import util.SymbolTable;

import java.util.*;

public class TypeCheckVisitor extends SemanticVisitor {

    ClassTreeNode classTreeNode;
    final ErrorHandler errorHandler;

    public TypeCheckVisitor(
            Hashtable<String, ClassTreeNode> classMap,
            ErrorHandler errorHandler
    ) {
        super(classMap);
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

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return result of the visit
     */
    public Object visit(Field node) {
        if (node.getInit() != null)
            node.getInit().accept(this);
        return null;
    }

    /**
     * Visit a method node
     *
     * @param node the method node
     * @return result of the visit
     */
    public Object visit(Method node) {
        classTreeNode.getMethodSymbolTable().enterScope();
        classTreeNode.getVarSymbolTable().enterScope();
        node.getFormalList().accept(this);
        String returnType = (String) node.getStmtList().accept(this);
        if (!typeConforms(returnType, node.getReturnType())) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    classTreeNode.getASTNode().getFilename(),
                    node.getStmtList().getLineNum() +
                            node.getStmtList().getSize(),
                    "return type '" + returnType + "' " +
                            "is not compatible with declared return type " +
                            "'" + node.getReturnType() + "' in method " +
                            "'" + node.getName() + "'"
            );
        }
        classTreeNode.getMethodSymbolTable().exitScope();
        classTreeNode.getVarSymbolTable().exitScope();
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
            if (!((Boolean) formalNode.accept(this))) {
                // TODO invalid formal name
                return null;
            }
            if (!formalNames.add(formalName)) {
                // TODO duplicate formal name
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
        if (!hasValidName(node.getName())) {
            // TODO Invalid formal name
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
                Expr expr = returnStmt.getExpr();
                if (expr != null) {
                    returnType = expr.getExprType();
                }
                if (it.hasNext()) {
                    // TODO return was not the last statement
                    break;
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

    /**
     * Visit a declaration statement node
     *
     * @param node the declaration statement node
     * @return result of the visit
     */
    public Object visit(DeclStmt node) {
        if (!hasValidName(node.getName())) {
            // TODO bad var name
        }
        if (!typeExists(node.getType())) {
            // TODO type does not exist
        }
        if (classTreeNode.getVarSymbolTable().peek(node.getName()) != null) {
            // TODO duplicate name
        }
        String rhsType = (String) node.getInit().accept(this);
        if (!typeConforms(rhsType, node.getType())) {
            // TODO rhs type does not match lhs
        }
        classTreeNode.getVarSymbolTable().add(node.getName(), node);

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
        expr.setExprType(
                (String) expr.accept(this)
        );
        return null;
    }

    /**
     * Visit an if statement node
     *
     * @param node the if statement node
     * @return result of the visit
     */
    public Object visit(IfStmt node) {
        node.getPredExpr().accept(this);
        node.getThenStmt().accept(this);
        node.getElseStmt().accept(this);
        return null;
    }

    /**
     * Visit a while statement node
     *
     * @param node the while statement node
     * @return result of the visit
     */
    public Object visit(WhileStmt node) {
        Expr predExpr = node.getPredExpr();
        predExpr.setExprType(
                (String) predExpr.accept(this)
        );
        node.getBodyStmt().accept(this);
        return null;
    }

    /**
     * Visit a for statement node
     *
     * @param node the for statement node
     * @return result of the visit
     */
    public Object visit(ForStmt node) {
        if (node.getInitExpr() != null)
            node.getInitExpr().setExprType(
                    (String) node.getInitExpr().accept(this)
            );
        if (node.getPredExpr() != null)
            node.getPredExpr().setExprType(
                    (String) node.getPredExpr().accept(this)
            );
        if (node.getUpdateExpr() != null)
            node.getUpdateExpr().setExprType(
                    (String) node.getUpdateExpr().accept(this)
            );
        node.getBodyStmt().accept(this);
        return null;
    }

    /**
     * Visit a break statement node
     *
     * @param node the break statement node
     * @return result of the visit
     */
    public Object visit(BreakStmt node) {
        return null;
    }

    /**
     * Visit a block statement node
     *
     * @param node the block statement node
     * @return result of the visit
     */
    public Object visit(BlockStmt node) {
        node.getStmtList().accept(this);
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
        if (expr != null) {
            return expr.accept(this);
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
                // TODO should not happen
                throw new RuntimeException("ExprList had a non-expr");
            }
            expr.setExprType((String) expr.accept(this));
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
        refNode.setExprType(refType);
        if (refType.equals("void") || isPrimitive(refType)) {
            // TODO ref is not a reference
            node.setExprType("Object");
            return node.getExprType();
        }

        // Check that the method is defined
        ClassTreeNode refClassNode = classMap.get(refType);
        String methodName = node.getMethodName();
        ASTNode methodNode = (ASTNode) refClassNode
                .getMethodSymbolTable()
                .lookup(methodName);
        if (!(methodNode instanceof Method method)) {
            // TODO method was not defined for the class
            node.setExprType("Object");
            return node.getExprType();
        }


        ExprList actualList = node.getActualList();
        actualList.accept(this);
        FormalList formalList = method.getFormalList();
        Iterator<ASTNode> formalIt = formalList.getIterator();
        for (Iterator<ASTNode> it = actualList.getIterator(); it.hasNext(); ) {
            Expr parameter = (Expr) it.next();
            if (!formalIt.hasNext()) {
                // TODO Wrong number of parameters
                node.setExprType("Object");
                return node.getExprType();
            }
            Formal formal = (Formal) formalIt.next();
            if (!typeExists(parameter.getExprType()) ||
                    !typeExists(formal.getType())
            ) {
                // TODO Parameter cannot be void
                node.setExprType("Object");
                return node.getExprType();
            }

            if (!typeConforms(parameter.getExprType(), formal.getType())) {
                // TODO non-conforming parameter type
                node.setExprType("Object");
                return node.getExprType();
            }
        }
        if (formalIt.hasNext()) {
            // TODO Wrong number of parameters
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
        if (isPrimitive(nodeType) || !classMap.containsKey(nodeType)) {
            // TODO not a valid reference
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
            // TODO not a reference type
            node.setExprType("Object[]");
        } else {
            if (!type.endsWith("[]")) {
                type = type + "[]";
            }
            node.setExprType(type);

        }
        String sizeType = (String) node.getSize().accept(this);
        if (!sizeType.equals("int")) {
            // TODO array index was not an int
        }
        return type;
    }

    /**
     * Visit an instanceof expression node
     *
     * @param node the instanceof expression node
     * @return result of the visit
     */
    public Object visit(InstanceofExpr node) {
        Expr expr = node.getExpr();
        expr.setExprType((String) expr.accept(this));
        String exprType = expr.getExprType();
        if (isPrimitive(exprType) ||
                !typeExists(exprType) ||
                !isReferenceType(exprType)
        ) {
            // TODO can't cast to primitive
            //      or class does not exist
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
        Expr expr = node.getExpr();
        expr.setExprType((String) expr.accept(this));
        String castType = node.getType();
        if (isPrimitive(castType) || !typeExists(castType)) {
            // TODO can't cast to primitive
            //      or class does not exist
            node.setExprType("Object");
        } else {
            node.setExprType(castType);
        }
        return expr.getExprType();
    }

    /**
     * Visit an assignment expression node
     *
     * @param node the assignment expression node
     * @return result of the visit
     */
    public Object visit(AssignExpr node) {
        Expr expr = node.getExpr();
        node.setExprType(
                (String) expr.accept(this)
        );

        return node.getExprType();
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
            // TODO index is not an int
        }
        node.setExprType(
                (String) node.getExpr().accept(this)
        );
        classTreeNode.getVarSymbolTable().add(
                node.getName() + "[" + indexExpr + "]",
                node
        );
        return node.getExprType();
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
    private Object visitBinaryEqOrNeExpr(BinaryCompExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (isPrimitive(lhsType) && isPrimitive(rhsType) &&
                !lhsType.equals(rhsType)
        ) {
            // TODO primitive type do not match
        }
        if (!typeConforms(lhsType, rhsType) &&
                !typeConforms(rhsType, lhsType)
        ) {
            // TODO types do not conform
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
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison not equals expression node
     *
     * @param node the binary comparison not equals expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompNeExpr node) {
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison expression node
     *
     * @param node the binary comparison expression node
     * @return result of the visit
     */
    private Object visitBinaryCompExpr(BinaryCompExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("int") || !rhsType.equals("int")) {
            // TODO not sure on type; not explicit in slides
            // Might show up in tests
            node.setExprType("boolean");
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
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison less than or equal to expression node
     *
     * @param node the binary comparison less than or equal to
     *             expression node
     * @return result of the visit
     */
    public Object visit(BinaryCompLeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison greater than expression node
     *
     * @param node the binary comparison greater than expression node
     * @return result of the visit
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
     * @return result of the visit
     */
    public Object visit(BinaryCompGeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary arithmetic expression node
     *
     * @param node the binary arithmetic expression node
     * @return result of the visit
     */
    private Object visitBinaryArithExpr(BinaryArithExpr node) {
        String lhsType = (String) node.getLeftExpr().accept(this);
        String rhsType = (String) node.getRightExpr().accept(this);
        if (!lhsType.equals("int") || !rhsType.equals("int")) {
            // TODO not sure on type; not explicit in slides
            // Might show up in tests
            node.setExprType("int");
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
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithMinusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithTimesExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithDivideExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return result of the visit
     */
    public Object visit(BinaryArithModulusExpr node) {
        return visitBinaryArithExpr(node);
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
            // TODO not sure on type; not explicit in slides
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
            // TODO unary neg only works on int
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
            // TODO unary not only works on boolean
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
        expr.setExprType(
                (String) expr.accept(this)
        );
        if (!(expr instanceof VarExpr) || !(expr instanceof ArrayExpr)) {
            // TODO the expr type is not valid
        }
        if (!expr.getExprType().equals("int")) {
            // TODO invalid type
        }
        return expr.getExprType();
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
        // TODO this and super live in the node.name, and the ref is null
        String varName = node.getName();
        if (node.getRef() == null) {
            if (varName.equals("null")) {
                node.setExprType("null");
            } else if (varName.equals("this")) {
                node.setExprType(classTreeNode.getName());
            } else if (varName.equals("super")) {
                ClassTreeNode parent = classTreeNode.getParent();
                if (parent == null) {
                    // TODO there is no super class
                } else {
                    node.setExprType(parent.getName());
                }
            } else {
                ASTNode var = (ASTNode) classTreeNode
                        .getVarSymbolTable()
                        .lookup(varName);
                if (!(var instanceof DeclStmt) &&
                        !(var instanceof Formal) &&
                        !(var instanceof Field) &&
                        !(var instanceof ArrayAssignExpr)
                ) {
                    // TODO syntax error?
                    node.setExprType("Object");
                } else {
                    String type;
                    if (var instanceof DeclStmt) {
                        type = ((DeclStmt) var).getType();
                    } else if (var instanceof Formal) {
                        type = ((Formal) var).getType();
                    } else if (var instanceof Field) {
                        type = ((Field) var).getType();
                    } else {
                        type = ((ArrayAssignExpr) var).getExprType();
                    }
                    node.setExprType(type);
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
            node.setExprType(
                    (String) node.getRef().accept(this)
            );
        } else {
            ASTNode var = (ASTNode) classTreeNode
                    .getVarSymbolTable()
                    .lookup(node.getName());
            if (!(var instanceof DeclStmt expr)) {
                // TODO syntax error?
                node.setExprType("Object");
            } else {
                String type = expr.getType();
                if (!type.endsWith("[]")) {
                    // TODO not a ArrayExpr
                }
                node.setExprType(type.substring(0, type.length() - 2));
            }
        }

        String indexType = (String) node.getIndex().accept(this);
        if (!indexType.equals("int")) {
            // TODO index is not an int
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
