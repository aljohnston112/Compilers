package codegenjvm;

import ast.*;

import java.io.*;
import java.util.*;

import util.ClassTreeNode;
import visitor.Visitor;

public class CodeGenVisitor extends Visitor {

    private final ClassTreeNode classTree;
    private PrintStream outputStream;
    private ClassTreeNode currentClass;
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    PrintStream methodOutput = new PrintStream(buffer, true);
    MethodFrame methodFrame;

    /**
     * Initializes this code generator visitor
     */
    public CodeGenVisitor(ClassTreeNode classTree) {
        this.outputStream = System.out;
        this.classTree = classTree;
        this.currentClass = classTree;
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

    private void enterScope() {
        enterScope(currentClass);
    }

    private void exitScope() {
        exitScope(currentClass);
    }

    private boolean isPrimitive(String type) {
        // TODO does not handle arrays
        return classTree.lookupClass(type) == null && !type.endsWith("[]");
    }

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
        currentClass = classTree.lookupClass(node.getName());
        enterScope();
        String className = node.getName();
        try {
            outputStream = new PrintStream(
                    new FileOutputStream(className + ".j")
            );
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Unable to create jasmine file :" + e);
        }

        outputStream.println(".source " + node.getFilename());
        outputStream.println(".class public " + className);
        outputStream.println(
                ".super " +
                        CodeGenHelper.getFullyQualifiedType(node.getParent())
        );
        outputStream.println(".implements java/lang/Cloneable");
        outputStream.println();
        visit(node.getMemberList());
        exitScope();
        return null;
    }

    private void flushMethodBuffer() {
        try {
            buffer.writeTo(outputStream);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write to .j file" + e);
        }
        buffer.reset();
    }

    /**
     * Visit a list node of members
     *
     * @param node the member list node
     * @return null
     */
    public Object visit(MemberList node) {
        List<ASTNode> fields = new ArrayList<>();
        List<ASTNode> methods = new ArrayList<>();

        Iterator<ASTNode> it = node.getIterator();
        while (it.hasNext()) {
            ASTNode member = it.next();
            if (member instanceof Field) {
                fields.add(member);
            } else if (member instanceof Method) {
                methods.add(member);
            } else {
                throw new RuntimeException(
                        "Idk something about member not being field or " +
                                "method ig"
                );
            }
        }

        // For the default constructor
        methodFrame = new MethodFrame();
        // 1 for "this"
        methodFrame.incrementLocalsSize();
        // 1 for "this" init
        methodFrame.incrementStackSize();
        it = fields.iterator();
        while (it.hasNext()) {
            it.next().accept(this);
        }

        // The default constructor
        // After fields since they may need stack space for initialization
        outputStream.println(".method public <init>()V");
        outputStream.println(".limit stack " + methodFrame.getMaxStackSize());
        outputStream.println(".limit locals " + methodFrame.getMaxLocalsSize());
        outputStream.println("    aload_0");
        outputStream.println(
                "    invokespecial " +
                        CodeGenHelper.getFullyQualifiedType(
                                currentClass.getParent().getName()
                        ) + ".<init>()V"
        );
        flushMethodBuffer();
        outputStream.println("    return");
        outputStream.println(".end method");
        outputStream.println();

        // The main method
        outputStream.println(
                ".method public static main([Ljava/lang/String;)V"
        );
        // 2 for the new "Main" and the dup "Main" to invoke main()
        outputStream.println(".limit stack 2");
        // 2 for "String[]" and "Main"
        outputStream.println(".limit locals 2");
        outputStream.println("    new Main");
        outputStream.println("    dup");
        outputStream.println("    invokespecial Main.<init>()V");
        outputStream.println("    astore_1");
        outputStream.println("    aload_1");
        outputStream.println("    invokevirtual Main.main()V");
        outputStream.println("    return");
        outputStream.println(".end method");
        outputStream.println();

        it = methods.iterator();
        while (it.hasNext()) {
            it.next().accept(this);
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
        String typeDescriptor =
                CodeGenHelper.convertTypeToDescriptor(node.getType());
        outputStream.print(
                ".field protected " + node.getName() + " " + typeDescriptor
        );

        int currentMaxStackSize = methodFrame.getMaxStackSize();
        if (node.getInit() != null) {
            outputStream.print(" = ");
            node.getInit().accept(this);
            outputStream.println();
        } else {
            // TODO  Default value
            // May need to write to method buffer
        }
        // The init may have more than one variable
        // so a single increments would not work
        methodFrame.updateMaxStackSizeIfNeeded(currentMaxStackSize);
        return null;
    }

    /**
     * Visit a method node
     *
     * @param node the method node
     * @return null
     */
    public Object visit(Method node) {
        methodFrame = new MethodFrame();
        enterScope();
        buffer.reset();

        // 1 for "this"
        methodFrame.incrementLocalsSize();
        // Nothing on the stack at method start

        // Add formals to the locals
        node.getFormalList().accept(this);

        outputStream.print(".method public " + node.getName() + "(");
        String returnTypeDescriptor =
                CodeGenHelper.convertTypeToDescriptor(node.getReturnType());
        outputStream.println(")" + returnTypeDescriptor);

        // Need to visit the statements to get the stack and locals size
        node.getStmtList().accept(this);
        outputStream.println(".limit stack " + methodFrame.getMaxStackSize());
        outputStream.println(".limit locals " + methodFrame.getMaxLocalsSize());
        outputStream.println(".throws java/lang/CloneNotSupportedException");
        flushMethodBuffer();
        outputStream.println(".end method");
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
        Iterator<ASTNode> it = node.getIterator();
        while (it.hasNext()) {
            it.next().accept(this);
        }
        return null;
    }

    /**
     * Visit a formal node
     *
     * @param node the formal node
     * @return null
     */
    public Object visit(Formal node) {
        methodFrame.incrementLocalsSize();
        return null;
    }

    /**
     * Visit a list node of statements
     *
     * @param node the statement list node
     * @return null
     */
    public Object visit(StmtList node) {
        // TODO missing return is not handled
        Iterator<ASTNode> it = node.getIterator();
        while (it.hasNext()) {
            it.next().accept(this);
        }
        return null;
    }

    /**
     * Visit a declaration statement node
     *
     * @param node the declaration statement node
     * @return null
     */
    public Object visit(DeclStmt node) {
        String varType = node.getType();
        String varName = node.getName();
        currentClass.getVarSymbolTable().add(varName, varType);
        int localIndex = methodFrame.addLocalVar(varName);
        int stackSizeBeforeInit = methodFrame.getStackSize();
        node.getInit().accept(this);
        if (isPrimitive(varType)) {
            methodOutput.println("    istore_" + localIndex);
        } else {
            methodOutput.println("    astore_" + localIndex);
        }
        // The variables, if any, used for initialization
        // are no longer on the stack
        if (methodFrame.getStackSize() > stackSizeBeforeInit) {
            methodFrame.setStackSize(stackSizeBeforeInit);
        }
        return null;
    }

    /**
     * Visit an expression statement node
     *
     * @param node the expression statement node
     * @return null
     */
    public Object visit(ExprStmt node) {
        Expr expr = node.getExpr();
        expr.accept(this);

        // Unused return type needs to be popped
        if (expr instanceof DispatchExpr dispatchExpr) {
            String objectType = dispatchExpr.getRefExpr().getExprType();
            Method method = (Method) classTree
                    .lookupClass(objectType)
                    .getMethodSymbolTable()
                    .lookup(dispatchExpr.getMethodName());
            if (!method.getReturnType().equals("void")) {
                methodOutput.println("    pop");
                methodFrame.decrementStackSize();
            }
        }

        // TODO Unused cast expressions need to be popped?
        if (expr instanceof CastExpr) {
            methodOutput.println("    pop");
            methodFrame.decrementStackSize();
        }

        // TODO probably more cases where the stack needs to be popped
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
        Expr expr = node.getExpr();
        if (expr == null) {
            methodOutput.println("    return");
        } else {
            throw new RuntimeException("Unimplemented");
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
        Iterator<ASTNode> it = node.getIterator();
        while (it.hasNext()) {
            it.next().accept(this);
        }
        return null;
    }

    /**
     * Visit a dispatch expression node
     *
     * @param node the dispatch expression node
     * @return null
     */
    public Object visit(DispatchExpr node) {
        int stackSizeBeforeInit = methodFrame.getStackSize();

        // TODO ref might be super or this
        Expr refExpr = node.getRefExpr();
        refExpr.accept(this);
        // The object to be messaged is on the stack

        // Add the args to the stack
        node.getActualList().accept(this);

        // Invoke the method
        String methodName = node.getMethodName();
        Method method = (Method) classTree
                .lookupClass(refExpr.getExprType())
                .getMethodSymbolTable()
                .lookup(methodName);
        String returnType = method.getReturnType();
        methodOutput.println(
                "    invokevirtual " +
                        CodeGenHelper.getFullyQualifiedType(
                                refExpr.getExprType()
                        ) + "." + methodName + "(" +
                        CodeGenHelper.convertActualListToDescriptor(
                                node.getActualList()
                        ) + ")" +
                        CodeGenHelper.convertTypeToDescriptor(returnType)
        );

        // There may be a return value on the stack
        if (returnType.equals("void")) {
            // The variables, if any, used for the dispatch
            // are no longer on the stack
            if (methodFrame.getStackSize() > stackSizeBeforeInit) {
                methodFrame.setStackSize(stackSizeBeforeInit);
            }
        } else {
            // The variables, if any, used for the dispatch
            // are no longer on the stack, but the return value is
            if (methodFrame.getStackSize() > stackSizeBeforeInit + 1) {
                methodFrame.setStackSize(stackSizeBeforeInit + 1);
            }
        }

        return null;
    }

    /**
     * Visit a new expression node
     *
     * @param node the new expression node
     * @return null
     */
    public Object visit(NewExpr node) {
        // Create the object
        String type = node.getType();
        methodOutput.println("    new " + type);
        methodFrame.incrementStackSize();

        // Dup it
        methodOutput.println("    dup");
        methodFrame.incrementStackSize();

        // Init the object
        methodOutput.println("    invokespecial " + type + ".<init>()V");
        methodFrame.decrementStackSize();
        return null;
    }

    /**
     * Visit a new array expression node
     *
     * @param node the new array expression node
     * @return null
     */
    public Object visit(NewArrayExpr node) {
        int stackSizeBeforeArrayCreation = methodFrame.getStackSize();

        // Get the index
        node.getSize().accept(this);

        // The variables, if any, used for the array size
        // are no longer on the stack
        if (methodFrame.getStackSize() > stackSizeBeforeArrayCreation) {
            methodFrame.setStackSize(stackSizeBeforeArrayCreation);
        }

        // Get the array type
        boolean isPrimitive = isPrimitive(node.getType());
        String type = CodeGenHelper.getFullyQualifiedType(node.getType());
        // Create the array
        if (isPrimitive) {
            methodOutput.println("    newarray " + type);
        } else {
            methodOutput.println("    anewarray " + type);
        }
        methodFrame.incrementStackSize();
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
        String nodeType = node.getType();
        Expr rhsExpr = node.getExpr();
        rhsExpr.accept(this);
        if (!nodeType.equals("Object") &&
                !nodeType.equals(rhsExpr.getExprType()) &&
                // TODO Not sure if upcast check is needed
                !node.getUpCast()
        ) {
            methodOutput.println("    checkcast " + nodeType);
        }
        return null;
    }

    /**
     * Visit an assignment expression node
     *
     * @param node the assignment expression node
     * @return null
     */
    public Object visit(AssignExpr node) {
        int stackSizeBeforeAssign = methodFrame.getStackSize();

        node.getExpr().accept(this);

        // Store the rhs to the variable on the lhs
        String type = node.getExprType();
        if (isPrimitive(type)) {
            methodOutput.print("    istore");
        } else {
            methodOutput.print("    astore");
        }
        int i = methodFrame.getLocalIndex(node.getName());
        if (i < 4) {
            methodOutput.println("_" + i);
        } else {
            methodOutput.println(" " + i);
        }

        // The variables used to do the assignment are no longer on the stack
        if (stackSizeBeforeAssign < methodFrame.getStackSize()) {
            methodFrame.setStackSize(stackSizeBeforeAssign);
        }

        return null;
    }

    /**
     * Visit an array assignment expression node
     *
     * @param node the array assignment expression node
     * @return null
     */
    public Object visit(ArrayAssignExpr node) {
        // Load the array object
        int stackSizeBeforeAssign = methodFrame.getStackSize();
        int array_local_index = methodFrame.getLocalIndex(node.getName());
        if (array_local_index > 0 && array_local_index < 4) {
            methodOutput.println("    aload_" + array_local_index);
        } else {
            methodOutput.println("    aload " + array_local_index);
        }
        methodFrame.incrementStackSize();

        // Load the index
        node.getIndex().accept(this);

        // Load the init
        node.getExpr().accept(this);

        // Do the assignment
        methodOutput.println("    iastore");

        // The variables, if any, used for the assignment
        // are no longer on the stack
        if (methodFrame.getStackSize() > stackSizeBeforeAssign) {
            methodFrame.setStackSize(stackSizeBeforeAssign);
        }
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
     * Visit a binary arithmetic plus expression node
     *
     * @param node the binary arithmetic plus expression node
     * @return null
     */
    public Object visit(BinaryArithPlusExpr node) {
        node.getLeftExpr().accept(this);
        node.getRightExpr().accept(this);
        methodOutput.println("    iadd");
        return null;
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return null
     */
    public Object visit(BinaryArithMinusExpr node) {
        node.getLeftExpr().accept(this);
        node.getRightExpr().accept(this);
        methodOutput.println("    isub");
        return null;
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return null
     */
    public Object visit(BinaryArithTimesExpr node) {
        node.getLeftExpr().accept(this);
        node.getRightExpr().accept(this);
        methodOutput.println("    imul");
        return null;
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return null
     */
    public Object visit(BinaryArithDivideExpr node) {
        node.getLeftExpr().accept(this);
        node.getRightExpr().accept(this);
        methodOutput.println("    idiv");
        return null;
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return null
     */
    public Object visit(BinaryArithModulusExpr node) {
        node.getLeftExpr().accept(this);
        node.getRightExpr().accept(this);
        methodOutput.println("    irem");
        return null;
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
        Expr expr = node.getExpr();
        if (expr instanceof ConstIntExpr constIntExpr) {
            int i = constIntExpr.getIntConstant();
            if (i == 1) {
                methodOutput.println("    iconst_m1");
                methodFrame.incrementStackSize();
            } else {
                expr.accept(this);
            }
        } else {
            expr.accept(this);
            methodOutput.println("    iconst_m1");
            methodOutput.println("    ixor");
            methodFrame.incrementStackSize();
        }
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
        if (node.getExprType().equals("null")) {
            methodFrame.incrementStackSize();
            methodOutput.println("    aconst_null");
        } else {
            int i = methodFrame.getLocalIndex(node.getName());
            methodFrame.incrementStackSize();
            if (isPrimitive(node.getExprType())) {
                methodOutput.print("    iload");
            } else {
                methodOutput.print("    aload");
            }
            if (i > 0 && i < 4) {
                methodOutput.println("_" + i);
            } else {
                methodOutput.println(" " + i);
            }
        }
        return null;
    }

    /**
     * Visit an array expression node
     *
     * @param node the array expression node
     * @return null
     */
    public Object visit(ArrayExpr node) {
        // Load the array object
        int stackSizeBeforeArrayAccess = methodFrame.getStackSize();
        int array_local_index = methodFrame.getLocalIndex(node.getName());
        if (array_local_index > 0 && array_local_index < 4) {
            methodOutput.println("    aload_" + array_local_index);
        } else {
            methodOutput.println("    aload " + array_local_index);
        }
        methodFrame.incrementStackSize();

        // Load the index
        node.getIndex().accept(this);

        // Get the value out of the array
        methodOutput.println("    iaload");

        // The variables, if any, used for the array access
        // are no longer on the stack
        if (methodFrame.getStackSize() > stackSizeBeforeArrayAccess) {
            methodFrame.setStackSize(stackSizeBeforeArrayAccess);
        }
        return null;
    }

    /**
     * Visit an int constant expression node
     *
     * @param node the int constant expression node
     * @return null
     */
    public Object visit(ConstIntExpr node) {
        int i = node.getIntConstant();
        methodFrame.incrementStackSize();
        if (i >= 0 && i <= 5) {
            methodOutput.println("    iconst_" + i);
        } else if (i >= -128 && i <= 127) {
            methodOutput.println("    bipush " + i);
        } else if (i >= -32768 && i <= 32767) {
            methodOutput.println("    sipush " + i);
        } else {
            methodOutput.println("    ldc " + i);
        }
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
        // TODO other escape characters
        methodOutput.println(
                "    ldc \"" + node.getConstant().replace(
                        "\\n",
                        "\\u000A"
                ) + "\""
        );
        methodFrame.incrementStackSize();
        return null;
    }

}