import java.lang.reflect.*;
import java.util.*;

public class DirectCoverageTest {
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("PASS: " + label);
    }
    static Object field(Object o, String name) throws Exception {
        Field f=o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o);
    }
    static TrainingExample row(double hours,double attendance,Category c) {
        return new TrainingExample(new double[]{hours,attendance,1,1,0,0,16,0,3,0},c);
    }
    static class FixedSamples extends DatasetManager {
        int calls;
        Category[] labels={Category.LOW,Category.MEDIUM,Category.HIGH,Category.LOW,Category.HIGH};
        @Override public List<TrainingExample> bootstrapTrainingData() {
            Category c=labels[calls++]; return List.of(row(1,60,c),row(4,90,c));
        }
    }
    public static void main(String[] args) throws Exception {
        var rows=List.of(row(1,60,Category.LOW),row(2,90,Category.LOW),row(3,60,Category.MEDIUM),row(4,90,Category.HIGH),row(5,60,Category.MEDIUM),row(6,90,Category.HIGH));
        var tree=new DecisionTree().grow(rows);
        TreeNode root=(TreeNode)field(tree,"root");
        check(root.featureIndex==0 && root.threshold==2.5 && !root.categorical,"Learned root: hours <= 2.5");
        check(root.right.featureIndex==1 && root.right.threshold==75 && !root.right.categorical,"Learned right split: attendance <= 75");
        var g=DecisionTree.class.getDeclaredMethod("calculateGini",int[].class,int.class);g.setAccessible(true);
        double impurity=(double)g.invoke(tree,new int[]{2,2,2},6);
        double weighted=(2*(double)g.invoke(tree,new int[]{2,0,0},2)+4*(double)g.invoke(tree,new int[]{0,2,2},4))/6;
        check(Math.abs(impurity-2.0/3)<1e-9&&Math.abs(weighted-1.0/3)<1e-9,"Root Gini 2/3; weighted Gini 1/3");
        var m=new FixedSamples();var forest=new RandomForest().train(m);var trees=(DecisionTree[])field(forest,"trees");
        check(m.calls==5&&trees.length==5,"Five distinct controlled sample requests");
        for(int i=0;i<trees.length;i++)check(trees[i].predict(rows.get(0).features())==m.labels[i],"Tree "+(i+1)+" learned from its assigned sample");
    }
}
