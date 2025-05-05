package codegenjvm;

import java.util.HashMap;

public class MethodFrame {

    private int maxStackSize = 0;
    private int stackSize = 0;
    private int maxLocalsSize = 0;
    private int localsSize = 0;
    private final HashMap<String, Integer> localVarMap = new HashMap<>();
    private int currentLocalIndex = 0;
    private int currentLabelNumber = 0;

    public int getMaxLocalsSize() {
        return maxLocalsSize;
    }

    public void incrementLocalsSize() {
        localsSize++;
        maxLocalsSize = Math.max(localsSize, maxLocalsSize);
    }

    public int getMaxStackSize() {
        return maxStackSize;
    }

    public void incrementStackSize() {
        stackSize++;
        maxStackSize = Math.max(stackSize, maxStackSize);
    }

    public void decrementStackSize() {
        stackSize--;
        if(stackSize < 0){
            throw new RuntimeException("Invalid stack size");
        }
    }

    public void updateMaxStackSizeIfNeeded(int maxStackSize) {
        this.maxStackSize = Math.max(this.maxStackSize, maxStackSize);
    }

    public int getStackSize() {
        return stackSize;
    }

    public void setStackSize(int stackSize) {
        this.stackSize = stackSize;
        updateMaxStackSizeIfNeeded(stackSize);
    }

    public int addLocalVar(String varName) {
        incrementLocalsSize();
        localVarMap.put(varName, ++currentLocalIndex);
        return currentLocalIndex;
    }

    public int getLocalIndex(String varName) {
        return localVarMap.get(varName);
    }

    public String getNextLabel(){
        return "L" + ++currentLabelNumber;
    }

}
