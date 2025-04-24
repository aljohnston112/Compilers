/* Bantam Java Compiler and Language Toolset.

   Copyright (C) 2007 by Marc Corliss (corliss@hws.edu) and 
                         E Christopher Lewis (lewis@vmware.com).
   ALL RIGHTS RESERVED.

   The Bantam Java toolset is distributed under the following 
   conditions:

     You may make copies of the toolset for your own use and 
     modify those copies.

     All copies of the toolset must retain the author names and 
     copyright notice.

     You may not sell the toolset or distribute it in 
     conjunction with a commerical product or service without 
     the expressed written consent of the authors.

   THIS SOFTWARE IS PROVIDED ``AS IS'' AND WITHOUT ANY EXPRESS 
   OR IMPLIED WARRANTIES, INCLUDING, WITHOUT LIMITATION, THE 
   IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A 
   PARTICULAR PURPOSE. 
*/

/**
 * Carefully sculpted (since we only added to it) by
 * Rogitha Luecke
 * Landen Hawley
 * and the submitter
 */
package semant;

import ast.*;
import util.*;
import visitor.*;

import java.util.*;
/**
 * The <tt>SemanticAnalyzer</tt> class performs semantic analysis.
 * In particular this class is able to perform (via the <tt>analyze()</tt>
 * method) the following tests and analyses: (1) legal inheritence
 * hierarchy (all classes have existing parent, no cycles), (2)
 * legal class member declaration, (3) there is a correct Main class
 * and main() method, and (4) each class member is correctly typed.
 * <p>
 * This class is incomplete and will need to be implemented by the student.
 */
public class SemanticAnalyzer {
    /**
     * Root of the AST
     */
    private Program program;

    /**
     * Root of the class hierarchy tree
     */
    private ClassTreeNode root;

    /**
     * Maps class names to ClassTreeNode objects describing the class
     */
    private Hashtable<String, ClassTreeNode>
            classMap = new Hashtable<String, ClassTreeNode>();

    /**
     * Ordered list of ClassTreeNode objects (breadth first)
     */
    private Vector<ClassTreeNode> orderedClassList = new Vector<ClassTreeNode>();

    /**
     * Object for error handling
     */
    private ErrorHandler errorHandler = new ErrorHandler();

    /**
     * Boolean indicating whether debugging is enabled
     */
    private boolean debug = false;

    /**
     * Maximum number of inherited and non-inherited fields that can
     * be defined for any one class
     */
    private final int MAX_NUM_FIELDS = 1500;

    /**
     * SemanticAnalyzer constructor
     *
     * @param program root of the AST
     * @param debug   boolean indicating whether debugging is enabled
     */
    public SemanticAnalyzer(Program program, boolean debug) {
        this.program = program;
        this.debug = debug;
    }

    /**
     * Analyze the AST checking for semantic errors and annotating the tree
     * Also builds an auxiliary class hierarchy tree
     *
     * @return root of the class hierarchy tree (needed for code generation)
     * <p>
     * Must add code to do the following:
     * 1 - build built-in class nodes in class hierarchy tree (already done) and
     * build and check the rest of the class hierarchy tree
     * 2 - build the environment for each class (adding class members only)
     * and check that members are declared properly
     * 3 - check that the Main class and main method are declared properly
     * 4 - type check each class member
     * See the lab manual for more details on each of these steps.
     */
    public ClassTreeNode analyze() {

        // list of class declarations
        ClassList classList = program.getClassList();

        // PART 1: class tree
        // build and check class hierarchy tree
        buildClassTree(classList);

        // PART 2: class symbol table
        // build class symbol table for members and check that members are
        // declared properly
        buildSymbolTable();

        // PART 3: Main class/main method
        // check that there is a Main class and main method
        checkMain();

        // PART 4: type checking
        // type check each member (fields and methods) of each user-defined class
        typeCheck();

        errorHandler.checkErrors();
        return root;

    }

    /**
     * Add built in classes to the class tree
     */
    private void updateBuiltins() {
        // create AST node for object
        Class_ astNode =
                new Class_(-1, "<built-in class>", "Object", null,
                        (MemberList) (new MemberList(-1))
                                .addElement(new Method(-1, "Object", "clone",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null)))));
        // create a class tree node for object, save in variable root
        root = new ClassTreeNode(astNode,
                /*built-in?*/true, /*extendable?*/true, classMap);
        // add object class tree node to the mapping
        classMap.put("Object", root);

        // note: String, TextIO, and Sys all have fields that are not
        // shown below.  Because these classes cannot be extended and
        // fields are protected, they cannot be accessed by other
        // classes, so they do not have to be included in the AST.

        // create AST node for String
        astNode =
                new Class_(-1, "<built-in class>",
                        "String", "Object",
                        (MemberList) (new MemberList(-1))
                                .addElement(new Method(-1, "int", "length",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "boolean", "equals",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "Object",
                                                        "str")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "String", "substring",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "int",
                                                        "beginIndex"))
                                                .addElement(new Formal(-1, "int",
                                                        "endIndex")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "String", "concat",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "String",
                                                        "str")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null)))));
        // create class tree node for String, add it to the mapping
        classMap.put("String", new ClassTreeNode(astNode, /*built-in?*/true,
                /*extendable?*/false, classMap));

        // create AST node for TextIO
        astNode =
                new Class_(-1, "<built-in class>",
                        "TextIO", "Object",
                        (MemberList) (new MemberList(-1))
                                .addElement(new Method(-1, "void", "readStdin",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "void", "readFile",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "String",
                                                        "readFile")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "void", "writeStdout",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "void", "writeStderr",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "void", "writeFile",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "String",
                                                        "writeFile")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "String", "getString",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "int", "getInt",
                                        new FormalList(-1),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "TextIO", "putString",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "String",
                                                        "str")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
                                .addElement(new Method(-1, "TextIO", "putInt",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "int",
                                                        "n")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null)))));
        // create class tree node for TextIO, add it to the mapping
        classMap.put("TextIO", new ClassTreeNode(astNode, /*built-in?*/true,
                /*extendable?*/false, classMap));

        // create AST node for Sys
        astNode =
                new Class_(-1, "<built-in class>",
                        "Sys", "Object",
                        (MemberList) (new MemberList(-1))
                                .addElement(new Method(-1, "void", "exit",
                                        (FormalList) (new FormalList(-1))
                                                .addElement(new Formal(-1, "int",
                                                        "status")),
                                        (StmtList) (new StmtList(-1))
                                                .addElement(new ReturnStmt(-1, null))))
		       /*
		       .addElement(new Method(-1, "int", "time",
					      new FormalList(-1), 
					      (StmtList)(new StmtList(-1))
				              .addElement(new ReturnStmt(-1, null))))
                       */
                );
        // create class tree node for Sys, add it to the mapping
        classMap.put("Sys", new ClassTreeNode(astNode, /*built-in?*/true,
                /*extendable?*/false, classMap));
    }


    /*************************************************************************
     *       You should not have to modify the code above this point         *
     *************************************************************************/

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
     * Build class hierarchy tree, checking to make sure it is well-formed
     * Broken up into three parts: (1) build class tree nodes, add nodes to
     * the mapping, and check for duplicate class names; (2) set parent links
     * of the nodes, and check if parent exists; (3) check that there are
     * no cycles in the graph (i.e., that it's a tree)
     *
     * @param classList list of AST class nodes
     */
    private void buildClassTree(ClassList classList) {
        updateBuiltins();
        String errorString = "";
        // (1) build class tree nodes, add nodes to
        //     the mapping, and check for duplicate class names
        Iterator<ASTNode> it = classList.getIterator();
        while (it.hasNext()) {
            ASTNode node = it.next();
            if (node instanceof Class_ class_) {
                String className = class_.getName();
                ClassTreeNode classNode = classMap.get(className);
                if (classNode == null) {
                    ClassTreeNode classTreeNode = new ClassTreeNode(
                            class_,
                            false,
                            true,
                            classMap
                    );
                    classMap.put(className, classTreeNode);
                } else {
                    if (classNode.isBuiltIn()) {
                        errorString = "built-in class '" + className +
                                "' cannot be redefined";
                    } else {
                        errorString = "duplicate class '" +
                                className +
                                "' (originally defined at line " +
                                classNode.getASTNode().getLineNum() +
                                ")";
                    }
                    errorHandler.register(
                            errorHandler.SEMANT_ERROR,
                            class_.getFilename(),
                            node.getLineNum(),
                            errorString
                    );
                }
            }
        }

        // (2) set parent links
        //     of the nodes, and check if parent exists
        for (ClassTreeNode classTreeNode : classMap.values()) {
            String parentClassName =
                    classTreeNode.getASTNode().getParent();
            if (parentClassName != null) {
                ClassTreeNode parentClass =
                        classMap.get(parentClassName);
                if (parentClass != null) {
                    if (!parentClass.isExtendable()) {
                        registerError(
                                classTreeNode,
                                classTreeNode.getASTNode(),
                                "class '" +
                                        classTreeNode.getName() +
                                        "' extends non-extendable " +
                                        "class '" + parentClassName +
                                        "'"
                        );
                    }
                    classTreeNode.setParent(parentClass);
                } else {
                    registerError(
                            classTreeNode,
                            classTreeNode.getASTNode(),
                            "class '" +
                                    classTreeNode.getName() +
                                    "' extends non-existent class '" +
                                    parentClassName + "'"
                    );
                }
            } else {
                if (!classTreeNode.getName().equals("Object"))
                    throw new RuntimeException(
                            "Parent was null; " +
                                    "was not triggered by any tests"
                    );
            }
        }

        // (3) check that there are
        //     no cycles in the graph (i.e., that it's a tree)
        for (ClassTreeNode node : classMap.values()) {
            if (!node.isBuiltIn()) {
                String className = node.getName();
                ClassTreeNode parentNode = node.getParent();
                boolean hasCycles = false;
                List<ClassTreeNode> cycle = new ArrayList<>();
                cycle.add(node);
                while (!hasCycles &&
                        parentNode != null &&
                        !parentNode.isBuiltIn()
                ) {
                    if (className.equals(parentNode.getName())) {
                        hasCycles = true;
                    } else {
                        cycle.add(parentNode);
                    }
                    parentNode = parentNode.getParent();
                }
                if (hasCycles) {
                    for (ClassTreeNode n : cycle) {
                        registerError(
                                n,
                                n.getASTNode(),
                                "inheritance cycle " +
                                        "found involving class '" +
                                        n.getName() + "'"
                        );
                    }

                    Iterator<ClassTreeNode> childIt =
                            node.getParent().getChildrenList();
                    node.setParent(classMap.get("Object"));
                    while (childIt.hasNext()) {
                        ClassTreeNode n = childIt.next();
                        if (n.getName().equals(node.getName())) {
                            childIt.remove();
                        }
                    }

                }
                if (parentNode == null) {
                    // Any output fails tests
                } else if (!parentNode.getName().equals("Object") &&
                        parentNode.isBuiltIn()
                ) {
                    // Any output fails tests
                }
            }
        }
    }

    /**
     * Build symbol table for each class
     * Note: builds symbol table only for class members not for locals
     * Must be done before any type checking can be done since classes may
     * contain code that refer to members in other classes
     * Note also: cannot build symbol table for a subclass before its
     * parent class (since child may use symbols in superclass).
     */
    private void buildSymbolTable() {
        ClassEnvVisitor classEnvVisitor =
                new ClassEnvVisitor(classMap, errorHandler);
        buildSymbolTable(classEnvVisitor, root);

        for (String key : classMap.keySet()) {
            ClassTreeNode currentNode = classMap.get(key);
            int number_of_fields =
                    currentNode.getVarSymbolTable().getSize() / 2;
            if (number_of_fields > MAX_NUM_FIELDS) {
                registerError(
                        currentNode,
                        currentNode.getASTNode(),
                        "Too many fields in class"
                );
            }
        }
    }

    /**
     * Helper method for recursively visiting subclasses
     * after the superclasses for them have had their
     * symbol tables built.
     *
     * @param classEnvVisitor The visitor that will build
     *                        the symbol tables.
     * @param node            The current class tree node.
     *                        It's symbol table will be built,
     *                        followed by its child classes.
     */
    private void buildSymbolTable(
            ClassEnvVisitor classEnvVisitor,
            ClassTreeNode node
    ) {
        classEnvVisitor.visit(node.getASTNode());
        Iterator<ClassTreeNode> children = node.getChildrenList();
        while (children.hasNext()) {
            buildSymbolTable(classEnvVisitor, children.next());
        }
    }

    /**
     * Check that Main class and main() method are defined correctly
     */
    private void checkMain() {
        ClassTreeNode mainNode = classMap.get("Main");
        if (mainNode == null) {
            String errorString = "no class 'Main' defined.";
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    errorString
            );
            return;
        }
        Object mainSymbol =
                mainNode.getMethodSymbolTable().lookup("main");
        Class_ mainClass = mainNode.getASTNode();
        if (mainSymbol == null) {
            registerError(
                    mainNode,
                    mainClass,
                    "no 'main' method defined in the " +
                            "'Main' class."
            );
            return;
        }
        if (!(mainSymbol instanceof Method mainMethod)) {
            // TODO main symbol was not a method
            registerError(
                    mainNode,
                    mainClass,
                    "main symbol was not a method"
            );
            return;
        }
        if (!mainMethod.getName().equals("main")) {
            throw new RuntimeException(
                    "main symbol misnamed; " +
                            "not triggered by any tests"
            );
        }

        MemberList memberList = mainClass.getMemberList();
        String fileName = mainClass.getFilename();
        int lineNum = memberList.getLineNum() + memberList.getSize();
        if (mainMethod.getFormalList().getSize() != 0) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    fileName,
                    lineNum,
                    "'main' method in class " +
                            "'Main' cannot take arguments"
            );
        }
        if (!mainMethod.getReturnType().equals("void")) {
            errorHandler.register(
                    errorHandler.SEMANT_ERROR,
                    fileName,
                    lineNum,
                    "'main' method in class 'Main' " +
                            "must be void"
            );
        }
    }

    /**
     * Type check each class member
     */
    private void typeCheck() {
        TypeCheckVisitor typeCheckVisitor =
                new TypeCheckVisitor(classMap, errorHandler);
        typeCheckVisitor.visit(program);
    }

}
