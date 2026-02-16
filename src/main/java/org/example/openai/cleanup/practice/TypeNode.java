package org.example.openai.cleanup.practice;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TypeNode {

    private String name;
    private List<TypeNode> children;

    public TypeNode(String name) {
        this.name = name;
        this.children = null;
    }

    public TypeNode(List<TypeNode> children) {
        this.name = null;
        this.children = children;
    }

    public TypeNode() {

    }

    public boolean isTuple() {
        return children != null;
    }

    public boolean isGeneric() {
        return name != null && Character.isUpperCase(name.charAt(0));
    }

    public String toStr() {
        if(!isTuple()) {
            return name;
        }
        StringBuilder sb = new StringBuilder("[");
        for(int i = 0; i < children.size(); i++) {
            if(i > 0) sb.append(",");
            sb.append(children.get(i).toStr());
        }
        sb.append("]");
        return  sb.toString();
    }

    public static TypeNode getReturnType(List<TypeNode> args, ToyFunction func) {
        if(args.size() != func.params.size()) {
            throw new IllegalArgumentException("Argument count mismatch");
        }

        Map<String, TypeNode> subs = new HashMap<>();
        
        for(int i = 0; i < args.size(); i++) {
            unify(func.params.get(i), args.get(i), subs);
        }
        
        return substitute(func.returnType, subs);
    }

    private static TypeNode substitute(TypeNode returnType, Map<String, TypeNode> subs) {
        return new TypeNode();
    }

    private static void unify(TypeNode expected, TypeNode typeNode1, Map<String, TypeNode> subs) {
        if(expected.isGeneric()) {
            String genericName = expected.name;

            if(subs.containsKey(genericName)) {
                TypeNode existing = subs.get(genericName);
//                if()
            }
        }
    }


    public static class ToyFunction {
        private List<TypeNode> params;
        private TypeNode returnType;

        public ToyFunction(List<TypeNode> params, TypeNode returnType) {
            this.params = params;
            this.returnType = returnType;
        }

        public String toStr() {
            StringBuilder sb = new StringBuilder("(");

            for(int i = 0; i < params.size(); i++) {
                if(i > 0) sb.append(",");
                sb.append(params.get(i).toStr());
            }

            sb.append(") -> ");

            sb.append(returnType.toStr());

            return sb.toString();
        }
    }
}
