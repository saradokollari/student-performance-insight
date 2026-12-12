# Student Performance Insight System

Use JDK 21. Open the project root in VS Code. Double-click Preview.bat on Windows to run data, workflow and screen checks and open the sample GUI. The preview uses a constant Medium prediction and illustrative rows from tests/Preview.java. Use real results for the final presentation.

Before starting, accept the invitation and clone the shared repository. Existing clones should switch to main and pull with a clean working tree. Create your branch once with the command for your role. Publish it from VS Code and open a pull request to main.

## Sara | Data, training integration and interface

Own SystemController.java, UserInterface.java and TrainingWorkflow.java. Keep the ten fields in Profile order. Coordinate DatasetManager edits with the comparison owner. Run the real model after the algorithms are merged. Verify save/reload, the 70% target, response times and usability. Record actual results and AI assistance.

## Forest owner | git switch -c forest

Complete RandomForest.java, DecisionTree.java and TreeNode.java. Keep the existing public methods and serialization. Request one fresh manager.bootstrapTrainingData() per tree. Retain trees only. Use TrainingExample.feature(index) and label(). At each node try a random subset of features and minimize weighted Gini on its own rows. Handle pure nodes and no gain. Count votes with ties resolved LOW, MEDIUM, HIGH. Preserve evaluate(). Document tree count, seed and split settings.

Add tests/ForestTest.java for cases 2.3 through 2.6, 2.12 and 2.13. Start with the six toy rows and force all features for this test. Expect hours <= 2.5 then attendance <= 75 on the right. Test voting and sampling separately.

## Comparison owner | git switch -c comparisons

Complete rank and apriori at the bottom of code/DatasetManager.java. Leave loading and training alone. The controller calls compareHigher and findPatterns. Use the existing Match and Pattern return types. You can call the static helpers on toy lists before the forest exists.

Rank strictly higher categories. Average absolute differences in hours / 7.5, attendance / 100 and age / 5 plus seven categorical mismatch indicators, dividing the sum by ten. Break ties by ascending ID. Return up to five and describe differing fields.

Use Apriori per observed group. Bin hours at 3 and 6, attendance at 60 and 80, with equality entering the upper bin. Keep combinations of at least two matching profile items meeting the percentage in any group. Compute support in every group, using null for empty groups. Add tests/ComparisonTest.java for 2.8, 2.9, 2.14 through 2.16 using N and P. Repeat with an edited profile.

## Real run after the algorithms are ready

From the project root run these commands one by one. Train once. Later launches only need the final command and the saved model and CSV.

    javac -encoding UTF-8 -d out code\*.java
    java -cp out TrainingWorkflow
    java -cp out UserInterface

Only load locally generated models. Keep out/ local. Each teammate needs data/Student_Performance.csv from the shared course dataset.
