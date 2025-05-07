package codegenjvm;

import ast.*;

import java.io.*;
import java.util.*;

import util.ClassTreeNode;
import util.SymbolTable;
import visitor.Visitor;

/**
 * Visits a ClassTreeNode and generates a .j file
 * for the classes contained in the node.
 * The .j files can be passed through Jasmine to generate class files.
 */
public class CodeGenVisitor extends Visitor {

    // Needed to look up classes
    private final ClassTreeNode classTree;
    private ClassTreeNode currentClass;

    // Output for the .j file
    private PrintStream outputStream;

    // These are needed as intermediate output for methods
    // as the stack and locals size are not known
    // before the code is printed
    private final ByteArrayOutputStream methodBuffer
            = new ByteArrayOutputStream();
    private final PrintStream methodOutput =
            new PrintStream(methodBuffer, true);

    // Holds frame information
    // Stack size, locals size, locals, labels
    private MethodFrame methodFrame;

    // Needed so postfix expressions can be executed after their line
    private final Queue<String> postLineQueue = new LinkedList<>();

    private boolean methodHasReturn = false;

    // Needed for the break statement
    private final Queue<String> loopEndQueue = new LinkedList<>();

    // Needed for conditionals to know where to jump if true
    private String conditionalJumpLabel;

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
        // TODO remove any local vars from the method frame
        SymbolTable varTable = node.getVarSymbolTable();
        methodFrame.removeLocals(varTable);
        varTable.exitScope();
        node.getMethodSymbolTable().exitScope();
    }

    /**
     * Enter a new scope in the current class.
     */
    private void enterScope() {
        enterScope(currentClass);
    }

    /**
     * Enter a new scope in the current class.
     */
    private void exitScope() {
        exitScope(currentClass);
    }

    /**
     * Checks if the given type is primitive.
     *
     * @param type The type name.
     * @return true if the given type is primitive, else false.
     */
    private boolean isPrimitive(String type) {
        return classTree.lookupClass(type) == null &&
                !type.endsWith("[]");
    }

    /**
     * Flushes the method buffer to the .j file,
     * then clears the method buffer.
     */
    private void flushAndClearMethodBuffer() {
        try {
            methodBuffer.writeTo(outputStream);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to write to .j file" + e
            );
        }
        methodBuffer.reset();
    }

    /**
     * Makes sure that the post-line queue is empty.
     *
     * @throws RuntimeException if the queue is not empty.
     */
    private void preLineCheck() {
        if (!postLineQueue.isEmpty()) {
            throw new RuntimeException(
                    "I do not think this should happen"
            );
        }
    }

    /**
     * Runs and executes stuff that should be done
     * after a line of code is complete such as
     * adding the bytecode in the post-line queue to the method buffer
     * and popping unused stuff on the queue.
     *
     * @param line The line this method runs after.
     * @param pop  true if the stack needs to be checked
     *             for stuff to be popped.
     */
    private void postLineCheck(ASTNode line, boolean pop) {

        if (pop) {
            // Unused return type needs to be popped
            if (line instanceof DispatchExpr dispatchExpr) {
                String refType = dispatchExpr.getRefExpr().getExprType();
                Method method = (Method) classTree
                        .lookupClass(refType)
                        .getMethodSymbolTable()
                        .lookup(dispatchExpr.getMethodName());
                if (!method.getReturnType().equals("void")) {
                    methodOutput.println("    pop");
                    methodFrame.decrementStackSize();
                }
            }

            // TODO Unused cast expressions need to be popped?
            if (line instanceof CastExpr) {
                methodOutput.println("    pop");
                methodFrame.decrementStackSize();
            }

            // TODO Unary inc and dec put stuff on the stack
            //      though javac does not always
            if ((line instanceof UnaryIncrExpr ||
                    line instanceof UnaryDecrExpr)
            ) {
                methodOutput.println("    pop");
                methodFrame.decrementStackSize();
            }
        }

        // TODO probably more cases where the stack needs to be popped

        // TODO will probably need to print label to next instruction
        //      for standalone boolean expressions

        while (!postLineQueue.isEmpty()) {
            methodOutput.println(postLineQueue.poll());
        }

    }

    /**
     * Emits a load instruction to the method buffer.
     *
     * @param varType The type of the var being loaded.
     * @param varName The name of the var being loaded.
     */
    private void emitLoad(String varType, String varName) {
        if (isPrimitive(varType)) {
            methodOutput.print("    iload");
        } else {
            methodOutput.print("    aload");
        }
        int i = methodFrame.getLocalIndex(varName);
        if (i < 4) {
            methodOutput.println("_" + i);
        } else {
            methodOutput.println(" " + i);
        }
    }

    /**
     * Emits a store instruction to the method buffer.
     *
     * @param varType The type of the var being loaded.
     * @param varName The name of the var being loaded.
     */
    private void emitStore(String varType, String varName) {
        if (isPrimitive(varType)) {
            methodOutput.print("    istore");
        } else {
            methodOutput.print("    astore");
        }
        int i = methodFrame.getLocalIndex(varName);
        if (i < 4) {
            methodOutput.println("_" + i);
        } else {
            methodOutput.println(" " + i);
        }
    }

    /**
     * Emits an ifeq to the current conditional label if
     * the given expression is a boolean variable or function.
     *
     * @param expr An expression
     */
    private void emitIfeqIfBooleanVarOrFunction(Expr expr) {
        if (expr instanceof DispatchExpr ||
                (expr instanceof VarExpr &&
                        expr.getExprType().equals("boolean"))
        ) {
            methodOutput.println("    ifeq " + conditionalJumpLabel);
            methodFrame.decrementStackSize();
        }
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

        // Create the .j file
        String className = node.getName();
        try {
            outputStream = new PrintStream(
                    new FileOutputStream(className + ".j")
            );
        } catch (FileNotFoundException e) {
            throw new RuntimeException(
                    "Unable to create jasmine file :" + e
            );
        }

        // Create the .j file header code
        String qualifiedParentType =
                CodeGenHelper.getFullyQualifiedType(node.getParent());
        outputStream.println(".source " + node.getFilename());
        outputStream.println(".class public " + className);
        outputStream.println(".super " + qualifiedParentType);
        outputStream.println(".implements java/lang/Cloneable");
        outputStream.println();

        // Add the fields and methods to the .j file
        visit(node.getMemberList());

        exitScope();

        return null;
    }

    /**
     * Writes the default constructor to the .j file.
     *
     * @param fields The fields of the class
     *               whose default constructor is being generated.
     */
    private void writeDefaultConstructor(List<ASTNode> fields) {
        methodFrame = new MethodFrame();
        methodFrame.addLocalVar("this");


        // The code for the initialization of fields
        // is written to the method buffer
        for (ASTNode field : fields) {
            field.accept(this);
        }

        // For the aload_0 below
        // Put here to avoid using the method buffer
        // After the fields since the fields are
        // initialized after the <init> call
        methodFrame.incrementStackSize();

        // Write the method header to the .j file
        // After fields since they may need stack space
        // for initialization
        outputStream.println(".method public <init>()V");
        outputStream.println(
                ".limit stack " + methodFrame.getMaxStackSize()
        );
        outputStream.println(
                ".limit locals " + methodFrame.getMaxLocalsSize()
        );

        // Write the init to the .j file
        outputStream.println("    aload_0");
        String qualifiedParentType =
                CodeGenHelper.getFullyQualifiedType(
                        currentClass.getParent().getName()
                );
        outputStream.println(
                "    invokespecial " +
                        qualifiedParentType + ".<init>()V"
        );

        // Write the field initialization code to the .j file
        flushAndClearMethodBuffer();

        // Write the end of the method to the .j file
        outputStream.println("    return");
        outputStream.println(".end method");
        outputStream.println();
    }

    /**
     * Writes the main method to the .j file.
     */
    private void writeMain() {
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
    }

    /**
     * Visit a list node of members
     *
     * @param node the member list node
     * @return null
     */
    public Object visit(MemberList node) {

        // Get the fields and methods out of the member list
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
                        "Idk something about member not being " +
                                "field or method ig"
                );
            }
        }

        // Write generated methods
        writeDefaultConstructor(fields);
        writeMain();

        // Write the rest of the methods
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
        String nodeName = node.getName();
        outputStream.println(
                ".field protected " + nodeName + " " +
                        typeDescriptor
        );

        int stackSizeBeforeInit = methodFrame.getStackSize();
        if (node.getInit() != null) {
            methodOutput.println("    aload_0");
            methodFrame.incrementStackSize();

            node.getInit().accept(this);

            String qualifiedClassName =
                    CodeGenHelper.getFullyQualifiedType(
                            currentClass.getName()
                    );
            methodOutput.println(
                    "    putfield " + qualifiedClassName + "." +
                            nodeName + " " + typeDescriptor
            );
            methodFrame.decrementStackSize();
            methodFrame.decrementStackSize();
        } else {
            // TODO Default value
            // Need to write to method buffer
        }

        // The variables, if any, used for initialization
        // are no longer on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeInit) {
            throw new RuntimeException("Wrong stack size");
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
        methodBuffer.reset();
        methodFrame = new MethodFrame();
        methodHasReturn = false;

        enterScope();

        methodFrame.addLocalVar("this");
        // Nothing on the stack at method start

        // Add formals to the locals
        node.getFormalList().accept(this);

        // Need to visit the statements
        // to get the stack and locals size
        // The bytecode is written to the method buffer
        node.getStmtList().accept(this);

        // There should not be anything on the stack
        if (methodFrame.getStackSize() != 0) {
            throw new RuntimeException("Invalid stack");
        }

        // Print the method header
        outputStream.print(".method public " + node.getName() + "(");
        outputStream.print(
                CodeGenHelper.convertFormalListToDescriptor(
                        node.getFormalList()
                )
        );
        String returnTypeDescriptor =
                CodeGenHelper.convertTypeToDescriptor(
                        node.getReturnType()
                );
        outputStream.println(")" + returnTypeDescriptor);
        outputStream.println(
                ".limit stack " + methodFrame.getMaxStackSize()
        );
        outputStream.println(
                ".limit locals " + methodFrame.getMaxLocalsSize()
        );
        outputStream.println(
                ".throws java/lang/CloneNotSupportedException"
        );

        // Print the method byte code
        flushAndClearMethodBuffer();
        if (!methodHasReturn) {
            outputStream.println("    return");
        }

        // Print the end of the method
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
        methodFrame.addLocalVar(node.getName());
        return null;
    }

    /**
     * Visit a list node of statements
     *
     * @param node the statement list node
     * @return null
     */
    public Object visit(StmtList node) {
        Iterator<ASTNode> it = node.getIterator();
        while (it.hasNext()) {
            preLineCheck();
            ASTNode next = it.next();
            next.accept(this);
            postLineCheck(next, true);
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

        // Add the var to the symbol table and stack
        String varType = node.getType();
        String varName = node.getName();
        currentClass.getVarSymbolTable().add(varName, varType);
        int localIndex = methodFrame.addLocalVar(varName);

        // Init the var
        int stackSizeBeforeInit = methodFrame.getStackSize();
        node.getInit().accept(this);

        // Only the final result of the init should be on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeInit + 1) {
            throw new RuntimeException("Wrong stack size");
        }

        emitStore(varType, varName);
        methodFrame.decrementStackSize();

        // The variables, if any, used for initialization
        // should not be on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeInit) {
            throw new RuntimeException("Wrong stack size");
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
        postLineCheck(expr, true);
        return null;
    }

    /**
     * Visit an if statement node
     *
     * @param node the if statement node
     * @return null
     */
    public Object visit(IfStmt node) {
        int stackSizeBefore = methodFrame.getStackSize();
        String elseLabel = methodFrame.getNextLabel();
        String endLabel = methodFrame.getNextLabel();

        Stmt elseStmt = node.getElseStmt();
        boolean elseHasBody = elseStmt instanceof BlockStmt;
        boolean elseBodyIsEmpty = !elseHasBody ||
                ((BlockStmt) elseStmt).getStmtList().getSize() == 0;

        if (!elseBodyIsEmpty) {
            conditionalJumpLabel = elseLabel;
        } else {
            conditionalJumpLabel = endLabel;
        }
        Expr predExpr = node.getPredExpr();
        predExpr.accept(this);

        emitIfeqIfBooleanVarOrFunction(predExpr);
        postLineCheck(predExpr, false);

        // The predicate should not have left anything on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }

        // The then block
        enterScope();
        node.getThenStmt().accept(this);
        exitScope();
        if (!elseBodyIsEmpty) {
            methodOutput.println("goto " + endLabel);
        }

        // The then block should not have left anything on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }

        // The else block
        if (!elseBodyIsEmpty) {
            methodOutput.println("  " + elseLabel + ":");
            enterScope();
            node.getElseStmt().accept(this);
            exitScope();

            // The else block should not have left
            // anything on the stack
            if (methodFrame.getStackSize() != stackSizeBefore) {
                throw new RuntimeException("Wrong stack size");
            }
        }

        methodOutput.println("  " + endLabel + ":");

        return null;
    }

    /**
     * Visit a while statement node
     *
     * @param node the while statement node
     * @return null
     */
    public Object visit(WhileStmt node) {
        int stackSizeBefore = methodFrame.getStackSize();
        enterScope();

        // Start before the predicate check
        String startLabel = methodFrame.getNextLabel();
        methodOutput.println(
                "  " + startLabel + ": ; start of while loop"
        );

        // The predicate
        String endLabel = methodFrame.getNextLabel();
        loopEndQueue.add(endLabel);
        conditionalJumpLabel = endLabel;
        Expr predExpr = node.getPredExpr();
        if (predExpr != null) {
            predExpr.accept(this);
            emitIfeqIfBooleanVarOrFunction(predExpr);
            postLineCheck(predExpr, false);
        }

        // There should be nothing on the stack after the predicate
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // The body
        node.getBodyStmt().accept(this);

        // There should be nothing on the stack
        // after the body's statements run
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // Go back to predicate check
        methodOutput.println(
                "    goto " + startLabel + " ; bottom of loop "
        );

        // End label
        methodOutput.println("  " + endLabel + ":");

        // There should not be anything left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }

        exitScope();
        return null;

    }

    /**
     * Visit a for statement node
     *
     * @param node the for statement node
     * @return null
     */
    public Object visit(ForStmt node) {
        int stackSizeBefore = methodFrame.getStackSize();
        enterScope();

        // The init
        Expr initExpr = node.getInitExpr();
        if (initExpr != null) {
            initExpr.accept(this);
        }
        postLineCheck(initExpr, true);

        // There should be nothing on the stack after the init
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // Start before the predicate check
        String startLabel = methodFrame.getNextLabel();
        methodOutput.println(
                "  " + startLabel + ": ; start of for loop"
        );

        // The predicate
        String endLabel = methodFrame.getNextLabel();
        loopEndQueue.add(endLabel);
        conditionalJumpLabel = endLabel;
        Expr predExpr = node.getPredExpr();
        if (predExpr != null) {
            predExpr.accept(this);
            emitIfeqIfBooleanVarOrFunction(predExpr);
            postLineCheck(predExpr, false);
        }

        // There should be nothing on the stack after the predicate
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // The body
        node.getBodyStmt().accept(this);

        // There should be nothing on the stack
        // after the body's statements run
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // The update
        Expr updateExpr = node.getUpdateExpr();
        if (updateExpr != null) {
            updateExpr.accept(this);
            postLineCheck(updateExpr, true);
        }

        // There should be nothing on the stack after the update
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
        }

        // Go back to predicate check
        methodOutput.println(
                "    goto " + startLabel + " ; end of for loop"
        );

        // End label
        methodOutput.println("  " + endLabel + ":");

        // There should not be anything left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }

        exitScope();
        return null;
    }

    /**
     * Visit a break statement node
     *
     * @param node the break statement node
     * @return null
     */
    public Object visit(BreakStmt node) {
        methodOutput.println("    goto " + loopEndQueue.poll());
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
        int stackSizeBefore = methodFrame.getStackSize();
        methodHasReturn = true;
        Expr expr = node.getExpr();

        if (expr == null) {
            methodOutput.println("    return");
        } else {
            expr.accept(this);

            // There should only be the thing
            // to be returned on the stack
            if (stackSizeBefore + 1 != methodFrame.getStackSize()) {
                throw new RuntimeException("Bad stack");
            }

            if (isPrimitive(expr.getExprType())) {
                methodOutput.println("    ireturn");
                methodFrame.decrementStackSize();
            } else {
                methodOutput.println("    areturn");
                methodFrame.decrementStackSize();
            }
        }

        // Nothing should have got added to the stack
        if (stackSizeBefore != methodFrame.getStackSize()) {
            throw new RuntimeException("Bad stack");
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
            ASTNode next = it.next();
            next.accept(this);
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

        // TODO ref might this; not sure if "this" matters
        Expr refExpr = node.getRefExpr();
        refExpr.accept(this);
        // The object to be messaged is on the stack

        // Add the args to the stack
        ExprList actuals = node.getActualList();
        actuals.accept(this);

        // Invoke the method
        String refType = refExpr.getExprType();
        String methodName = node.getMethodName();
        Method method = (Method) classTree
                .lookupClass(refType)
                .getMethodSymbolTable()
                .lookup(methodName);

        String qualifiedRefType =
                CodeGenHelper.getFullyQualifiedType(refType);
        String actualListDescriptor =
                CodeGenHelper.convertActualListToDescriptor(actuals);
        String returnType = method.getReturnType();
        String qualifiedReturnType =
                CodeGenHelper.convertTypeToDescriptor(returnType);
        if (refExpr instanceof VarExpr varExpr &&
                varExpr.getName().equals("super")
        ) {
            methodOutput.println(
                    "    invokespecial " +
                            qualifiedRefType + "." + methodName +
                            "(" + actualListDescriptor + ")" +
                            qualifiedReturnType
            );
        } else {
            methodOutput.println(
                    "    invokevirtual " +
                            qualifiedRefType + "." + methodName +
                            "(" + actualListDescriptor + ")" +
                            qualifiedReturnType
            );
        }

        // Actuals and messaged object are not on the stack
        int numberOfActuals = actuals.getSize();
        for (int i = 0; i < numberOfActuals; i++) {
            methodFrame.decrementStackSize();
        }
        methodFrame.decrementStackSize();

        // There may be a return value on the stack
        if (returnType.equals("void")) {
            // The variables, if any, used for the dispatch
            // should not be on the stack
            int currentStackSize = methodFrame.getStackSize();
            if (currentStackSize != stackSizeBeforeInit) {
                throw new RuntimeException("Wrong stack size");
            }
        } else {
            // The return type is added to the stack
            methodFrame.incrementStackSize();

            // The variables, if any, used for the dispatch
            // should not be on the stack, but the return value is
            int currentStackSize = methodFrame.getStackSize();
            if (currentStackSize != stackSizeBeforeInit + 1) {
                throw new RuntimeException("Wrong stack size");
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
        methodOutput.println(
                "    invokespecial " + type + ".<init>()V"
        );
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

        // Only the final result of the size
        // should have been added to the stack
        int currentStackSize = methodFrame.getStackSize();
        if (currentStackSize != stackSizeBeforeArrayCreation + 1) {
            throw new RuntimeException("Wrong stack size");
        }

        // Get the array type
        String nodeType = node.getType();
        boolean isPrimitive = isPrimitive(nodeType);
        String qualifiedType =
                CodeGenHelper.getFullyQualifiedType(node.getType());

        // Create the array
        if (isPrimitive) {
            methodOutput.println("    newarray " + qualifiedType);
        } else {
            methodOutput.println("    anewarray " + qualifiedType);
        }
        return null;
    }

    /**
     * Visit an instanceof expression node
     *
     * @param node the instanceof expression node
     * @return null
     */
    public Object visit(InstanceofExpr node) {
        int stackSizeBefore = methodFrame.getStackSize();
        node.getExpr().accept(this);

        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException(
                    "Wrong stack size before instanceof"
            );
        }

        String type =
                CodeGenHelper.getFullyQualifiedType(node.getType());
        methodOutput.println("    instanceof " + type);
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
            String typeDescriptor =
                    CodeGenHelper.getFullyQualifiedType(nodeType);
            methodOutput.println("    checkcast " + typeDescriptor);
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

        String refName = node.getRefName();
        boolean hasRef = refName != null;
        boolean fromThis = hasRef && refName.equals("this");
        boolean fromSuper = hasRef && refName.equals("super");
        String currentClassName = currentClass.getName();
        if (fromThis || fromSuper) {
            emitLoad(currentClassName, "this");
            methodFrame.incrementStackSize();
        }

        // The rhs
        Expr rhs = node.getExpr();
        rhs.accept(this);

        if (rhs instanceof AssignExpr) {
            emitLoad(
                    rhs.getExprType(),
                    ((AssignExpr) rhs).getName()
            );
            methodFrame.incrementStackSize();
        }

        int currentStackSize = methodFrame.getStackSize();
        if (fromThis || fromSuper) {
            // The rhs should have added only one thing to the stack
            // after the ref to this or super was pushed
            if (currentStackSize != stackSizeBeforeAssign + 2) {
                throw new RuntimeException("Wrong stack size");
            }
        } else {
            // The rhs should have added only one thing to the stack
            if (currentStackSize != stackSizeBeforeAssign + 1) {
                throw new RuntimeException("Wrong stack size");
            }
        }

        // Store the rhs in the var
        String type = node.getExprType();
        String name = node.getName();
        if (fromThis | fromSuper) {
            String qualifiedClassName =
                    CodeGenHelper.getFullyQualifiedType(
                            currentClassName
                    );
            String typeDescriptor =
                    CodeGenHelper.convertTypeToDescriptor(type);
            methodOutput.println(
                    "    putfield " + qualifiedClassName + "." +
                            name + " " + typeDescriptor
            );
            methodFrame.decrementStackSize();
            methodFrame.decrementStackSize();
        } else {
            emitStore(type, name);
            methodFrame.decrementStackSize();
        }

        // The variables used to do the assignment
        // should not be on the stack
        if (stackSizeBeforeAssign < methodFrame.getStackSize()) {
            throw new RuntimeException("Wrong stack size");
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
        int stackSizeBeforeAssign = methodFrame.getStackSize();

        // Load the array object
        String nodeName = node.getName();
        emitLoad(
                node.getExprType() + "[]",
                nodeName
        );
        methodFrame.incrementStackSize();

        // Load the index
        node.getIndex().accept(this);

        // The index should only be one thing on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeAssign + 2) {
            throw new RuntimeException("Wrong stack size");
        }

        // Load the init
        node.getExpr().accept(this);

        // The init should only be one thing on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeAssign + 3) {
            throw new RuntimeException("Wrong stack size");
        }

        // Do the assignment
        if (isPrimitive(node.getExprType())) {
            methodOutput.println("    iastore");
        } else {
            methodOutput.println("    aastore");
        }
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();

        // The variables, if any, used for the assignment
        // are no longer on the stack
        if (methodFrame.getStackSize() != stackSizeBeforeAssign) {
            throw new RuntimeException("Wrong stack size");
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
        int stackSizeBefore = methodFrame.getStackSize();

        node.getLeftExpr().accept(this);

        // The lhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
        }

        node.getRightExpr().accept(this);

        // The rhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 2) {
            throw new RuntimeException("Wrong stack size");
        }

        switch (node.getOpName()) {
            case "==":
                methodOutput.println(
                        "    if_icmpne " + conditionalJumpLabel
                );
                break;
            case "!=":
                methodOutput.println(
                        "    if_icmpeq " + conditionalJumpLabel
                );
                break;
            default:
                throw new RuntimeException("Invalid operation");
        }
        // It is the caller's responsibility to add the label
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();

        // Nothing should be left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }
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
        int stackSizeBefore = methodFrame.getStackSize();

        node.getLeftExpr().accept(this);

        // The lhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
        }

        node.getRightExpr().accept(this);

        // The rhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 2) {
            throw new RuntimeException("Wrong stack size");
        }

        switch (node.getOpName()) {
            case ">":
                methodOutput.println(
                        "    if_icmple " + conditionalJumpLabel
                );
                break;
            case ">=":
                methodOutput.println(
                        "    if_icmplt " + conditionalJumpLabel
                );
                break;
            case "<":
                methodOutput.println(
                        "    if_icmpge " + conditionalJumpLabel
                );
                break;
            case "<=":
                methodOutput.println(
                        "    if_icmpgt " + conditionalJumpLabel
                );
                break;
            default:
                throw new RuntimeException("Invalid operation");
        }

        // It is the caller's responsibility to add the label
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();

        // Nothing should be left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore) {
            throw new RuntimeException("Wrong stack size");
        }
        return null;
    }

    /**
     * Visit a binary comparison less than expression node
     *
     * @param node the binary comparison less than expression node
     * @return null
     */
    public Object visit(BinaryCompLtExpr node) {
        visitBinaryCompExpr(node);
        return null;
    }

    /**
     * Visit a binary comparison less than or equal to expression node
     *
     * @param node the binary comparison less than or equal to
     *             expression node
     * @return null
     */
    public Object visit(BinaryCompLeqExpr node) {
        visitBinaryCompExpr(node);
        return null;
    }

    /**
     * Visit a binary comparison greater than expression node
     *
     * @param node the binary comparison greater than expression node
     * @return null
     */
    public Object visit(BinaryCompGtExpr node) {
        visitBinaryCompExpr(node);
        return null;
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
        visitBinaryCompExpr(node);
        return null;
    }

    /**
     * Visits a binary arithmetic expression,
     *
     * @param node The expr.
     * @return null
     */
    private Object visitBinaryArithExpr(BinaryArithExpr node) {
        int stackSizeBefore = methodFrame.getStackSize();

        node.getLeftExpr().accept(this);

        // The lhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
        }

        node.getRightExpr().accept(this);

        // The rhs should only add a single thing to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 2) {
            throw new RuntimeException("Wrong stack size");
        }

        switch (node.getOpName()) {
            case "+":
                methodOutput.println("    iadd");
                break;
            case "-":
                methodOutput.println("    isub");
                break;
            case "*":
                methodOutput.println("    imul");
                break;
            case "/":
                methodOutput.println("    idiv");
                break;
            case "%":
                methodOutput.println("    irem");
                break;
            default:
                throw new RuntimeException("Invalid operation");
        }

        // It is the caller's responsibility to add the label
        methodFrame.decrementStackSize();

        // Only the result should be left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
        }
        return null;
    }

    /**
     * Visit a binary arithmetic plus expression node
     *
     * @param node the binary arithmetic plus expression node
     * @return null
     */
    public Object visit(BinaryArithPlusExpr node) {
        visitBinaryArithExpr(node);
        return null;
    }

    /**
     * Visit a binary arithmetic minus expression node
     *
     * @param node the binary arithmetic minus expression node
     * @return null
     */
    public Object visit(BinaryArithMinusExpr node) {
        visitBinaryArithExpr(node);
        return null;
    }

    /**
     * Visit a binary arithmetic times expression node
     *
     * @param node the binary arithmetic times expression node
     * @return null
     */
    public Object visit(BinaryArithTimesExpr node) {
        visitBinaryArithExpr(node);
        return null;
    }

    /**
     * Visit a binary arithmetic divide expression node
     *
     * @param node the binary arithmetic divide expression node
     * @return null
     */
    public Object visit(BinaryArithDivideExpr node) {
        visitBinaryArithExpr(node);
        return null;
    }

    /**
     * Visit a binary arithmetic modulus expression node
     *
     * @param node the binary arithmetic modulus expression node
     * @return null
     */
    public Object visit(BinaryArithModulusExpr node) {
        visitBinaryArithExpr(node);
        return null;
    }

    /**
     * Visit a binary logical AND expression node
     *
     * @param node the binary logical AND expression node
     * @return null
     */
    public Object visit(BinaryLogicAndExpr node) {
        // Jump to end if false
        Expr lhs = node.getLeftExpr();
        lhs.accept(this);
        emitIfeqIfBooleanVarOrFunction(lhs);

        // Jump to end if the rhs is false
        Expr rhs = node.getRightExpr();
        rhs.accept(this);
        emitIfeqIfBooleanVarOrFunction(rhs);
        return null;
    }

    /**
     * Visit a binary logical OR expression node
     *
     * @param node the binary logical OR expression node
     * @return null
     */
    public Object visit(BinaryLogicOrExpr node) {
        String rhsLabel = methodFrame.getNextLabel();
        String endLabel = methodFrame.getNextLabel();
        String oldLabel = conditionalJumpLabel;

        // Jump to rhs if false
        conditionalJumpLabel = rhsLabel;
        Expr lhs = node.getLeftExpr();
        lhs.accept(this);
        emitIfeqIfBooleanVarOrFunction(lhs);

        // Go to end if true
        methodOutput.println("    goto " + endLabel);

        methodOutput.println(rhsLabel + ":");

        // Jump to end if the rhs is false
        conditionalJumpLabel = oldLabel;
        Expr rhs = node.getRightExpr();
        rhs.accept(this);
        emitIfeqIfBooleanVarOrFunction(rhs);

        methodOutput.println(endLabel + ":");
        return null;
    }

    /**
     * Visit a unary negation expression node
     *
     * @param node the unary negation expression node
     * @return null
     */
    public Object visit(UnaryNegExpr node) {
        int stackSizeBefore = methodFrame.getStackSize();

        Expr expr = node.getExpr();
        if (expr instanceof ConstIntExpr constIntExpr) {
            int i = constIntExpr.getIntConstant();
            if (i == 1) {
                methodOutput.println("    iconst_m1");
                methodFrame.incrementStackSize();
            } else {
                expr.accept(this);
            }

            // The expression should only leave the thing
            // to be negated added to the stack
            if (methodFrame.getStackSize() != stackSizeBefore + 1) {
                throw new RuntimeException("Wrong stack size");
            }
        } else {
            expr.accept(this);

            // The expression should only leave the thing
            // to be negated added to the stack
            if (methodFrame.getStackSize() != stackSizeBefore + 1) {
                throw new RuntimeException("Wrong stack size");
            }

            methodOutput.println("    iconst_m1");
            methodOutput.println("    ixor");
        }

        // The negated expression should be
        // the only thing added to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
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
     * Emits the byte code for a prefix inc or dec
     * for an array element to the method buffer.
     *
     * @param arrayExpr The array element expression.
     * @param isInc     true if an inc should be emitted,
     *                  else false for a dec.
     */
    private void prefixIncOrDecArrayElement(
            ArrayExpr arrayExpr,
            boolean isInc
    ) {
        int stackSizeBeforeArray = methodFrame.getStackSize();

        // Load array ref
        emitLoad(
                arrayExpr.getExprType() + "[]",
                arrayExpr.getName()
        );
        methodFrame.incrementStackSize();

        // Index
        arrayExpr.getIndex().accept(this);

        // Array element
        arrayExpr.accept(this);

        // Add/sub one to/from array element
        methodOutput.println("    iconst_1");
        methodFrame.incrementStackSize();
        if (isInc) {
            methodOutput.println("    iadd");
        } else {
            methodOutput.println("    isub");
        }
        methodFrame.decrementStackSize();

        // Store the result
        methodOutput.println("    iastore");
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();
        methodFrame.decrementStackSize();

        if (methodFrame.getStackSize() >
                stackSizeBeforeArray
        ) {
            throw new RuntimeException("Bad stack");
        }
    }

    /**
     * Emits the byte code for a prefix inc or dec
     * for an array element to the post-line queue.
     *
     * @param arrayExpr The array element expression.
     * @param isInc     true if an inc should be emitted,
     *                  else false for a dec.
     */
    private void postfixIncOrDecArrayElement(
            ArrayExpr arrayExpr,
            boolean isInc
    ) {
        // Save the current method buffer since
        // the inc/dec will be written to it
        String bufferBefore = methodBuffer.toString();
        methodBuffer.reset();
        prefixIncOrDecArrayElement(arrayExpr, isInc);

        // Save the inc/dec to the postfix queue
        String bufferAfter = methodBuffer.toString();
        postLineQueue.add(bufferAfter);

        // Set the method buffer back to what it was
        methodBuffer.reset();
        methodOutput.print(bufferBefore);
    }

    /**
     * Visit a unary increment or decrement expression node
     *
     * @param node the unary increment expression node
     * @return null
     */
    public Object visitUnaryIncrOrDecrExpr(UnaryExpr node) {
        int stackSizeBefore = methodFrame.getStackSize();
        Expr expr = node.getExpr();
        if (node.isPostfix()) {
            switch (node.getOpName()) {
                case "++":
                    if (expr instanceof VarExpr varExpr) {
                        int i = methodFrame
                                .getLocalIndex(varExpr.getName());
                        postLineQueue.add("    iinc " + i + " 1");
                    } else if (expr instanceof ArrayExpr arrayExpr) {
                        postfixIncOrDecArrayElement(
                                arrayExpr,
                                true
                        );
                    } else {
                        throw new RuntimeException("Unimplemented");
                    }
                    break;
                case "--":
                    if (expr instanceof VarExpr varExpr) {
                        int i = methodFrame
                                .getLocalIndex(varExpr.getName());
                        postLineQueue.add("    iinc " + i + " -1");
                    } else if (expr instanceof ArrayExpr arrayExpr) {
                        postfixIncOrDecArrayElement(
                                arrayExpr,
                                false
                        );
                    } else {
                        throw new RuntimeException("Unimplemented");
                    }
                    break;
                default:
                    throw new RuntimeException("Invalid op name");
            }
        } else { // prefix
            switch (node.getOpName()) {
                case "++":
                    if (expr instanceof VarExpr varExpr) {
                        int i = methodFrame
                                .getLocalIndex(varExpr.getName());
                        methodOutput.println("    iinc " + i + " 1");
                    } else if (expr instanceof ArrayExpr arrayExpr) {
                        prefixIncOrDecArrayElement(
                                arrayExpr,
                                true
                        );
                    } else {
                        throw new RuntimeException("Unimplemented");
                    }
                    break;
                case "--":
                    if (expr instanceof VarExpr varExpr) {
                        int i = methodFrame
                                .getLocalIndex(varExpr.getName());
                        methodOutput.println("    iinc " + i + " -1");
                    } else if (expr instanceof ArrayExpr arrayExpr) {
                        prefixIncOrDecArrayElement(
                                arrayExpr,
                                false
                        );
                    } else {
                        throw new RuntimeException("Unimplemented");
                    }
                    break;
                default:
                    throw new RuntimeException("Invalid op name");
            }
        }

        if (expr instanceof VarExpr varExpr) {
            varExpr.accept(this);
        } else if (expr instanceof ArrayExpr arrayExpr) {
            arrayExpr.accept(this);
        } else {
            throw new RuntimeException("Unimplemented");
        }

        // The incremented or decremented expression should be
        // the only thing added to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
        }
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
        int stackSizeBefore = methodFrame.getStackSize();

        String varName = node.getName();
        String exprType = node.getExprType();
        SymbolTable varSymbolTable = currentClass.getVarSymbolTable();
        if (exprType.equals("null")) {
            // var is null
            methodOutput.println("    aconst_null");
            methodFrame.incrementStackSize();
        } else if (methodFrame.containsVar(varName)) {
            // var is local
            emitLoad(exprType, varName);
            methodFrame.incrementStackSize();
        } else if (varSymbolTable.lookup(varName) != null) {
            // var is in an enclosing scope
            String className = currentClass.getName();
            emitLoad(className, "this");
            methodFrame.incrementStackSize();
            String qualifiedClassName =
                    CodeGenHelper.getFullyQualifiedType(className);
            String typeDescriptor =
                    CodeGenHelper.convertTypeToDescriptor(exprType);
            methodOutput.println(
                    "getfield " + qualifiedClassName + "." +
                            node.getName() + " " + typeDescriptor
            );
        } else if (varName.equals("super")) {
            // var is the super class
            String className = currentClass.getParent().getName();
            emitLoad(className, "this");
            methodFrame.incrementStackSize();
        } else if (node.getRef() != null &&
                node.getRef().getExprType().endsWith("[]") &&
                node.getName().equals("length")
        ) {
            node.getRef().accept(this);
            methodOutput.println("    arraylength");
        } else {
            throw new RuntimeException("Unimplemented");
        }

        // The var should be the only thing added to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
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
        int stackSizeBefore = methodFrame.getStackSize();

        // Load the array object
        emitLoad(
                node.getExprType() + "[]",
                node.getName()
        );
        methodFrame.incrementStackSize();

        // Load the index
        node.getIndex().accept(this);

        // Only the array and the index
        // should have been added to the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 2) {
            throw new RuntimeException("Wrong stack size");
        }

        // Get the value out of the array
        if (isPrimitive(node.getExprType())) {
            methodOutput.println("    iaload");
        } else {
            methodOutput.println("    aaload");
        }
        methodFrame.decrementStackSize();

        // Only the array element should have been left on the stack
        if (methodFrame.getStackSize() != stackSizeBefore + 1) {
            throw new RuntimeException("Wrong stack size");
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
        if (i >= 0 && i <= 5) {
            methodOutput.println("    iconst_" + i);
        } else if (i >= -128 && i <= 127) {
            methodOutput.println("    bipush " + i);
        } else if (i >= -32768 && i <= 32767) {
            methodOutput.println("    sipush " + i);
        } else {
            methodOutput.println("    ldc " + i);
        }
        methodFrame.incrementStackSize();
        return null;
    }

    /**
     * Visit a boolean constant expression node
     *
     * @param node the boolean constant expression node
     * @return null
     */
    public Object visit(ConstBooleanExpr node) {
        String i = node.getConstant();
        if (i.equals("true")) {
            methodOutput.println("    iconst_1");
        } else {
            methodOutput.println("    iconst_0");
        }
        methodFrame.incrementStackSize();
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