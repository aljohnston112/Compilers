package codegenjvm;

import util.SymbolTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A method frame containing data for the JVM.
 * <p>
 * It holds information about the current stack and locals sizes.
 * It keeps track of the max stack and max locals sizes
 * over all method calls, which can then be queried to
 * determine the required stack and locals sizes needed
 * by the JVM for the method.
 * <p>
 * Also generates unique labels,
 * and keeps track of variable indices in the locals.
 * <p>
 * This method frame can only be used for one method.
 */
public class MethodFrame {

    private final HashMap<String, Integer> localVarMap =
            new HashMap<>();
    private int maxLocalsSize = 0;
    private int localsSize = 0;

    private int currentLocalIndex = 0;

    private int maxStackSize = 0;
    private int stackSize = 0;

    private int currentLabelNumber = 0;

    /**
     * Returns the max locals size seen
     * since this method frame has been created.
     *
     * @return the max locals size seen.
     */
    public int getMaxLocalsSize() {
        return maxLocalsSize;
    }

    /**
     * Increments the locals size by one.
     */
    private void incrementLocalsSize() {
        localsSize++;
        maxLocalsSize = Math.max(localsSize, maxLocalsSize);
    }

    // TODO local vars may be removed

    /**
     * Adds a local var to the locals array
     * and assigns it a unique index.
     *
     * @param varName The name of the local variable.
     * @return The index the local variable was assigned to.
     */
    public int addLocalVar(String varName) {
        incrementLocalsSize();
        localVarMap.put(varName, currentLocalIndex++);
        return currentLocalIndex - 1;
    }

    /**
     * Gets the locals index of the given local var.
     *
     * @param varName The name of the local variable.
     * @return The index of the local var,
     * or null if the local var does not exist.
     */
    public int getLocalIndex(String varName) {
        return localVarMap.get(varName);
    }

    /**
     * Returns the max stack size seen
     * since this method frame has been created.
     *
     * @return the max stack size seen.
     */
    public int getMaxStackSize() {
        return maxStackSize;
    }

    /**
     * Increments the stack size by one.
     */
    public void incrementStackSize() {
        stackSize++;
        maxStackSize = Math.max(stackSize, maxStackSize);
    }

    /**
     * Decrements the stack size by one.
     *
     * @throws RuntimeException if the stack size becomes negative.
     */
    public void decrementStackSize() {
        stackSize--;
        if (stackSize < 0) {
            throw new RuntimeException("Invalid stack size");
        }
    }

    /**
     * Gets the current stack size.
     *
     * @return The current stack size.
     */
    public int getStackSize() {
        return stackSize;
    }

    /**
     * Gets a unique label.
     *
     * @return A unique label.
     */
    public String getNextLabel() {
        return "L" + ++currentLabelNumber;
    }

    public void removeLocals(SymbolTable varTable) {
        // Sort from highest index to lowest
        List<Map.Entry<String, Integer>> entries =
                new ArrayList<>(localVarMap.entrySet());
        entries.sort(
                (a, b) -> Integer.compare(b.getValue(), a.getValue())
        );
        for (Map.Entry<String, Integer> entry : entries) {
            String var = entry.getKey();
            if(varTable.peek(var) != null){
                localVarMap.remove(var);
                currentLocalIndex--;
                localsSize--;
            } else {
                break;
            }
        }
    }

    public boolean containsVar(String varName) {
        return localVarMap.containsKey(varName);
    }

}