package codegenjvm;

import util.ClassTreeNode;

import java.util.Iterator;

public class JVMCodeGenerator {

    private ClassTreeNode classTree;
    private boolean debugCodeGen;

    public JVMCodeGenerator(
            ClassTreeNode classTree,
            boolean debugCodeGen
    ) {
        this.classTree = classTree;
        this.debugCodeGen = debugCodeGen;
    }

    public void generate() {
        generate(classTree);
    }

    private void generate(ClassTreeNode classTree) {
        if(!classTree.isBuiltIn()){
            String className = classTree.getName();
            System.out.println(className);
            CodeGenVisitor codeGenVisitor = new CodeGenVisitor();
            codeGenVisitor.visit(classTree.getASTNode());
        }
        Iterator<ClassTreeNode> childrenIt = classTree.getChildrenList();
        while(childrenIt.hasNext()){
            generate(childrenIt.next());
        }
    }

}