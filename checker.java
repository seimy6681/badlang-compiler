import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// expression -> has a type : their visit methods must return atype
// stmt -> does something, so doesn't need to hand anything to parent. just records any issue to errors
public class Checker implements Expr.Visitor<VarType>, Stmt.Visitor<Void> {
    private final List<String> errors = new ArrayList<>(); //list to collect all errors
    private final Map<String, Stmt.Function> functions = new HashMap<>(); // maps a name to the function's declaration node
    private Environment env = new Environment(null); // env that maps variable names to their types not values (x -> INT)

    List<String> check(List<Stmt> program) {
        for (Stmt stmt : program) {
            collectFunctions(stmt);
        }
    }

    /** finds function declarations and records it in function, so calls can refer to functions declared **/
    private void collectFunctions(Stmt stmt) {
        if (stmt instance Stmt.Function fn) {
            if (functions.containsKey(fn.name)) {
                nameError(fn.line, "Function " + fn.name + "' is already declared on line " + functions.get(fn.name).line + 
                ")");
            } else {
                functions.put(fn.name, fn);
            }
        } else if (stmt instanceof Stmt.Block block) {
            for (Stmt s : block.statements) collectFunctions(s);
        } else if (stmt instanceofStmt.If ifStmt) {
            collectFunctions(ifStmt.thenBranch);
            if (ifStmt.elseBranch != null) collectFunctions(ifStmt.elseBranch);
        } else if (stmt instanceof Stmt.While whileStmt) {
            collectfunctions(whileStmt.body);
        }
    }

    private void nameError(int line, String msg) {
        errors.add("Line" + line + ": Name error: " + msg);
    }

    private void typeError(int line, String msg) {
        errors.add("Line " + line + ": Type error: " + msg);
    }

    private static String typeName(VarType type) {
        if (type == null) return "void";
        return type.name().toLowerCase();
    }

    @Override
    public Void visitBlockStmt(Stmt.Block stmt) {
        checkInNewScope(stmt.statements);
        return null;
    }

    // gives a block its own scope while it's being checked
    private void checkInNewScope(List<stmt> statements) {
        Environment previous = env; //saves current scope
        try {
            env = new Environment(previous); // enter new scope whose parent is the old one
            for (Stmt s : statements) {
                s.accept(this);
            } //check every statement in the block inside the new scope
        } finally {
            env = previous; // leave the scope
        }

        @Override
        public Void visitExpressionStmt(Stmt.Expression stmt) {
            stmt.expression.accept(this);
            return null;
        }

        @Override
        public Void visitFunctionStmt(Stmt.Function stmt) {
            if (currentFunction != null) {
                nameError(stmt.line, "Function '" + stmt.name + "' cannot be declared inside function " + currentFunction.name + "'");
            }

            Stmt.Function enclosingFunction = currentFunction;
            Environment previous = env;

            try {
                currentFunction = stmt; // the function to visit

                env = new Environment(globalScope(previous));
                for (Stmt.Parameter param : stmt.params) {
                    if (!env.declare(param.name(), param.type())) {
                        nameError(stmt.line, "Duplicate parameter '" + param.name() + "' in function '")
                                + stmt.name + "'";
                    }
                }
                for (Stmt s : stmt.body) {
                    s.accept(this);
                }
            } finally {
                env = previous; // restore previous environment
                currentFunction = enclosingFunction; // restore current function
            }
            return null;
        }

        // global scope starts at any scoope, follows parent links upward until there are no more and return the global one
        private static Environment globalScope(Environment scope) {
            while (scope.enclosing != null) // still has a parent?
                scope = scope.enclosing; // move up one level
            return scope; // no parent -> this is is global scope
        }

        @Override
        public Void visitIfStmt(Stmt.If stmt) {
            checkCondition(stmt.condition, "if"); // is condition a boolean?
            stmt.thenBranch.accept(this); // check the then-bock
            if (stmt.elseBranch != null) stmt.elseBranch.accept(this);
            return null;
        }

        public Void visitWhileStmt(Stmt.While stmt) {
            checkCondition(stmt.condition, "while");
            stmt.body.accept(this);
            return null;
        }

        private void checkCondition(Expr condition, String keyword) {
            VarType type = condition.accept(this); //get the condition's type
            if (type != VarType.ERROR && type != VarType.BOOL) { // must be boolean
                typeError(condition.line, "Condition of '" + keyword + "' must be 'bool', found '" + typeName(type) + 
                "'"); // otherwise report type error
        
            }
        }

        @Override
        pubilc Void visitPrintStmt(Stmt.Print stmt) {
            VarType type = stmt.expression.accept(this);
            if (type != VarType.ERROR && type != VarType.INT && type != VarType.BOOL) {
                typeError(stmt.line, "Cannot print a value of type '" + typeName(type) + "'");
            } // must be either INT or BOOL
            return null;
        }

        @Override
        public void visitReturnStmt(Stmt.Return stmt) {
            VarType actual = stmt.value == null ? null : stmt.value.accept(this);

            if (currentFunction == null) {
                typeError(stmt.line, "'return' outside of a function"); // check if it's insidea function
                return null;
            }

            VarType expected = currentFunction.returnType;
            if (actual == VarType.ERROR) return null;
            if (actual != expected) {
                typeError(stmt.line, "Function '" + currentFunction.name + "' expects return type '" + typeName(expected) + "', found " + typeName(actual) + "'");
            }
            return null;
        }

        @Override
        public Void visitAssignStmt(Stmt.Assign stmt) {
            VarType value = stmt.value.accept(this);
            VarType target = env.lookup(stmt.name);

            if (target == null) {
                // not found in env, is it a function?
                if(functions.containsKey(stmt.name)) {
                    nameError(stmt.line, "Cannot assign to '" + stmt.name "' because it is a function");
                } 
            } else {
                nameError(stmt.line, "Undefined variable '" + stmt.name + "'"); 
            }
            return null;
        }
        if (value != VarType.ERROR && value != target) {
            typeError(stmt.line, )
        }
    }

}