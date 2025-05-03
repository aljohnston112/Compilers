package codegenjvm;

import ast.*;
import java.util.*;

import visitor.Visitor;

public class CodeGenVisitor extends Visitor {
    
    /**
     * Initializes this code generator visitor
     */
    public CodeGenVisitor() {
        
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
        return null;
    }

    /**
     * Visit a list node of classes
     *
     * @param node the class list node
     * @return null
     */
    public Object visit(ClassList node) {
        return null;
    }

    /**
     * Visit a class node
     *
     * @param node the class node
     * @return null
     */
    public Object visit(Class_ node) {
        System.out.println(".source " + node.getFilename());
        System.out.println(".class " + node.getName());
        System.out.println(".super " + node.getParent());
        System.out.println(".implements java/lang/Cloneable");
        System.out.println();

        visit(node.getMemberList());

        return null;
    }

    /**
     * Visit a list node of members
     *
     * @param node the member list node
     * @return null
     */
    public Object visit(MemberList node) {
        Iterator<ASTNode> it = node.getIterator();
        HashSet<ASTNode> fields = new HashSet<>();
        HashSet<ASTNode> methods = new HashSet<>();
        while(it.hasNext()){
            ASTNode member = it.next();
            if(member instanceof Field){
                fields.add(member);
            } else if (member instanceof Method){
                methods.add(member);
            } else {
                throw new RuntimeException("Idk something about member not being field or method ig");
            }
        }

        it = fields.iterator();
        while(it.hasNext()){
            visit(it.next());
        }

        it = methods.iterator();
        while(it.hasNext()){
            visit(it.next());
        }
        return null;
    }

    /**
     * Visit a field node
     *
     * @param node the field node
     * @return null
     */
    public Object visit(Field node) {
                                                        // Convert type to descriptor?
        System.out.print(".field protected " + node.getName() + " " + node.getType());
        
        if(node.getInit() != null){
            System.out.print(" = ");
            visit(node.getInit());
            System.out.println();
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
        return null;
    }

    /**
     * Visit a list node of formals
     *
     * @param node the formal list node
     * @return null
     */
    public Object visit(FormalList node) {
        return null;
    }

    /**
     * Visit a formal node
     *
     * @param node the formal node
     * @return null
     */
    public Object visit(Formal node) {
        return null;
    }

    /**
     * Visit a list node of statements
     *
     * @param node the statement list node
     * @return null
     */
    public Object visit(StmtList node) {
        return null;
    }
    
    /**
     * Visit a declaration statement node
     *
     * @param node the declaration statement node
     * @return null
     */
    public Object visit(DeclStmt node) {
        return null;
    }

    /**
     * Visit an expression statement node
     *
     * @param node the expression statement node
     * @return null
     */
    public Object visit(ExprStmt node) {
        return null;
    }

    /**
     * Visit an if statement node
     *
     * @param node the if statement node
     * @return null
     */
    public Object visit(IfStmt node) {
        return null;
    }

    /**
     * Visit a while statement node
     *
     * @param node the while statement node
     * @return null
     */
    public Object visit(WhileStmt node) {
        return null;
    }

    /**
     * Visit a for statement node
     *
     * @param node the for statement node
     * @return null
     */
    public Object visit(ForStmt node) {
        return null;
    }

    /**
     * Visit a break statement node
     *
     * @param node the break statement node
     * @return null
     */
    public Object visit(BreakStmt node) {
        return null;
    }

    /**
     * Visit a block statement node
     *
     * @param node the block statement node
     * @return null
     */
    public Object visit(BlockStmt node) {
        return null;
    }

    /**
     * Visit a return statement node
     *
     * @param node the return statement node
     * @return null
     */
    public Object visit(ReturnStmt node) {
        return null;
    }

    /**
     * Visit a list node of expressions
     *
     * @param node the expression list node
     * @return null
     */
    public Object visit(ExprList node) {
        return null;
    }

    /**
     * Visit a dispatch expression node
     *
     * @param node the dispatch expression node
     * @return null
     */
    public Object visit(DispatchExpr node) {
        return null;
    }

    /**
     * Visit a new expression node
     *
     * @param node the new expression node
     * @return null
     */
    public Object visit(NewExpr node) {
        return null;
    }

    /**
     * Visit a new array expression node
     *
     * @param node the new array expression node
     * @return null
     */
    public Object visit(NewArrayExpr node) {
        return null;
    }

    /**
     * Visit an instanceof expression node
     *
     * @param node the instanceof expression node
     * @return null
     */
    public Object visit(InstanceofExpr node) {
        return null;
    }

    /**
     * Visit a cast expression node
     *
     * @param node the cast expression node
     * @return null
     */
    public Object visit(CastExpr node) {
        return null;
    }

    /**
     * Visit an assignment expression node
     *
     * @param node the assignment expression node
     * @return null
     */
    public Object visit(AssignExpr node) {
        return null;
    }

    /**
     * Visit an array assignment expression node
     *
     * @param node the array assignment expression node
     * @return null
     */
    public Object visit(ArrayAssignExpr node) {
        return null;
    }

    /**
     * Visit a binary comparison expression equals or not equals node
     *
     * @param node the binary comparison expression node
     * @return null
     */
    private Object visitBinaryEqOrNeExpr(BinaryCompExpr node) {
        return null;
    }

    /**
     * Visit a binary comparison equals expression node
     *
     * @param node the binary comparison equals expression node
     * @return null
     */
    public Object visit(BinaryCompEqExpr node) {
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison not equals expression node
     *
     * @param node the binary comparison not equals expression node
     * @return null
     */
    public Object visit(BinaryCompNeExpr node) {
        return visitBinaryEqOrNeExpr(node);
    }

    /**
     * Visit a binary comparison expression node
     *
     * @param node the binary comparison expression node
     * @return null
     */
    private Object visitBinaryCompExpr(BinaryCompExpr node) {
        return null;
    }

    /**
     * Visit a binary comparison less than expression node
     *
     * @param node the binary comparison less than expression node
     * @return null
     */
    public Object visit(BinaryCompLtExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison less than or equal to expression node
     *
     * @param node the binary comparison less than or equal to
     *             expression node
     * @return null
     */
    public Object visit(BinaryCompLeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary comparison greater than expression node
     *
     * @param node the binary comparison greater than expression node
     * @return null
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
     * @return null
     */
    public Object visit(BinaryCompGeqExpr node) {
        return visitBinaryCompExpr(node);
    }

    /**
     * Visit a binary arithmetic expression node
     *
     * @param node the binary arithmetic expression node
     * @return null
     */
    private Object visitBinaryArithExpr(BinaryArithExpr node) {
        return null;
    }

    /**
     * Visit a binary arithmetic plus expression node
     *
     * @param node the binary arithmetic plus expression node
     * @return null
     */
    public Object visit(BinaryArithPlusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return null
     */
    public Object visit(BinaryArithMinusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return null
     */
    public Object visit(BinaryArithTimesExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return null
     */
    public Object visit(BinaryArithDivideExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return null
     */
    public Object visit(BinaryArithModulusExpr node) {
        return visitBinaryArithExpr(node);
    }

    /**
     * Visit a binary logical expression node
     *
     * @param node the binary logical expression node
     * @return null
     */
    private Object visitBinaryLogicExpr(BinaryLogicExpr node) {
        return null;
    }

    /**
     * Visit a binary logical AND expression node
     *
     * @param node the binary logical AND expression node
     * @return null
     */
    public Object visit(BinaryLogicAndExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a binary logical OR expression node
     *
     * @param node the binary logical OR expression node
     * @return null
     */
    public Object visit(BinaryLogicOrExpr node) {
        return visitBinaryLogicExpr(node);
    }

    /**
     * Visit a unary negation expression node
     *
     * @param node the unary negation expression node
     * @return null
     */
    public Object visit(UnaryNegExpr node) {
        return null;
    }

    /**
     * Visit a unary NOT expression node
     *
     * @param node the unary NOT expression node
     * @return null
     */
    public Object visit(UnaryNotExpr node) {
        return null;
    }

    /**
     * Visit a unary increment or decrement expression node
     *
     * @param node the unary increment expression node
     * @return null
     */
    public Object visitUnaryIncrOrDecrExpr(UnaryExpr node) {
        return null;
    }

    /**
     * Visit a unary increment expression node
     *
     * @param node the unary increment expression node
     * @return null
     */
    public Object visit(UnaryIncrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a unary decrement expression node
     *
     * @param node the unary decrement expression node
     * @return null
     */
    public Object visit(UnaryDecrExpr node) {
        return visitUnaryIncrOrDecrExpr(node);
    }

    /**
     * Visit a variable expression node
     *
     * @param node the variable expression node
     * @return null
     */
    public Object visit(VarExpr node) {
        return null;
    }

    /**
     * Visit an array expression node
     *
     * @param node the array expression node
     * @return null
     */
    public Object visit(ArrayExpr node) {
        return null;
    }

    /**
     * Visit an int constant expression node
     *
     * @param node the int constant expression node
     * @return null
     */
    public Object visit(ConstIntExpr node) {
        return null;
    }

    /**
     * Visit a boolean constant expression node
     *
     * @param node the boolean constant expression node
     * @return null
     */
    public Object visit(ConstBooleanExpr node) {
        return null;
    }

    /**
     * Visit a string constant expression node
     *
     * @param node the string constant expression node
     * @return null
     */
    public Object visit(ConstStringExpr node) {
        return null;
    }
    
}