package edu.wisc;

import java.util.HashMap;
import java.util.Map;

/**
 * One scope for the type checker (P4).
 *
 * this one maps names to TYPES: the checker only needs to know
 * "x is an int", not "x is 5".
 *
 * Scopes are linked into a chain through `enclosing`:
 *
 *     [block scope] ──▶ [function scope] ──▶ [global scope] ──▶ null
 *
 * - declare() only looks at THIS scope, so a duplicate in the same scope is an
 *   error, but shadowing an outer variable is allowed.
 * - lookup() searches this scope first, then walks outward to the global scope.
 */
public class Environment {

    // The parent scope (the one this scope is nested inside).
    // null means this is the outermost (global) scope.
    // final: a scope's parent never changes after it is created.
    final Environment enclosing;

    // The variables declared directly in THIS scope: name → declared type.
    // Variables from outer scopes are NOT stored here; they're reached through `enclosing`.
    private final Map<String, VarType> values = new HashMap<>();

    /**
     * Creates a new, empty scope nested inside `enclosing`.
     *   new Environment(null)    → the global scope
     *   new Environment(current) → a block's scope (see checkInNewScope)
     *   new Environment(global)  → a function's scope (see visitFunctionStmt)
     */
    Environment(Environment enclosing) {
        this.enclosing = enclosing;
    }

    /**
     * Declares a new variable (or parameter) in THIS scope.
     *
     * @return true if it was added; false if the name is already declared
     *         in this same scope, so the caller can report a name error:
     *           int x; int x;               → false ("already declared in this scope")
     *           fun int f(int a, int a)     → false ("Duplicate parameter 'a'")
     *
     * Only this scope is checked, not the outer ones, so shadowing is allowed:
     *           int x; { int x; }           → true (the inner x hides the outer x)
     */
    boolean declare(String name, VarType type) {
        if (values.containsKey(name)) {   // already in THIS scope → duplicate
            return false;
        }
        values.put(name, type);           // record name → type
        return true;
    }

    /**
     * Finds the type of a variable, searching from the innermost scope outward.
     *
     * @return the type of the NEAREST declaration of `name`,
     *         or null if no scope in the chain declares it.
     *         The checker turns null into "Undefined variable 'name'".
     *
     * Example, chain [z:INT] → [y:INT, x:INT] → [x:BOOL]:
     *   lookup("z") → INT   (found in the first scope)
     *   lookup("x") → INT   (found in the middle scope; the global x:BOOL is shadowed)
     *   lookup("w") → null  (not in any scope)
     */
    VarType lookup(String name) {
        if (values.containsKey(name)) {   // 1. declared in this scope? use it
            return values.get(name);
        }
        if (enclosing != null) {          // 2. otherwise ask the parent scope (recursive)
            return enclosing.lookup(name);
        }
        return null;                      // 3. reached the global scope and not found
    }
}