# Student Performance Insight System

**CSCI 370 · Queens College · Group 4**  
Sara Dokollari, Md Uddin and Jensen Cruz

A Java desktop application that estimates a student's academic performance from ten profile characteristics. Students can explore how their study habits and circumstances compare with those of other students in the dataset.

## Features

- **Estimate performance** — A Random Forest of five decision trees predicts Low, Medium or High performance.
- **Compare students** — View up to five similar students with higher recorded performance. A smaller distance means a closer match. Comparison is disabled for High estimates because there is no higher category.
- **Find patterns** — Apriori finds combinations of characteristics that match the student's profile. Each percentage shows how common that combination is within one performance group.

## Run the application

Install **JDK 21** and open a terminal in the project root, where `code/`, `data/` and `tests/` are located. The application uses Java Swing and requires no external libraries.

### First run

Run these commands in Windows PowerShell, one line at a time.

```powershell
javac -encoding UTF-8 -d out code/*.java tests/*.java
java -cp out TrainingWorkflow
java -cp out UserInterface
```

The first command compiles the application and tests. The second trains the classifier, reports its accuracy and saves the model and preprocessing rules to `out/student.model`. The third opens the desktop application.

### Subsequent runs

```powershell
java -cp out UserInterface
```

Keep `data/Student_Performance.csv` in place. The application reads it at startup for comparisons and patterns. If the saved model is missing, run `TrainingWorkflow` again. After changing the dataset or training logic, repeat the first-run steps.

## Try an example

| Profile field | Value | Profile field | Value |
| --- | --- | --- | --- |
| Study hours | 2 | Attendance | 75% (enter 75) |
| Study method | Notes | Travel time | 15–30 min |
| Internet access | Yes | Extracurriculars | No |
| School type | Public | Parent education | Graduate |
| Age | 16 | Gender | Female |

1. Select **Estimate performance**. With the included dataset and model trained as above, this profile returns **Low**.
2. Select **Compare students** to see the closest higher-performing students and how their profiles differ.
3. Set **Min. support (%)** to `25` and select **Find patterns**. A combination qualifies if at least 25% of students in any one group share it.

Editing the profile clears the previous estimate. Select **Estimate performance** again to use the updated values.

## Run the tests

After compiling, run each test from the project root. The tests use Java checks and require no separate test framework.

| Command | Coverage |
| --- | --- |
| `java -cp out DatasetManagerTest` | CSV loading, cleaning, imputation, splitting and sampling |
| `java -cp out DecisionTreeTest` | Tree construction, routing boundaries and stopping conditions |
| `java -cp out RandomForestTest` | Voting, tie resolution, training and held-out accuracy |
| `java -cp out TrainingWorkflowTest` | Evaluation, saving and reloading with controlled test predictions |
| `java -cp out ComparisonTest` | Ranking, ties, pattern support and controller integration |
| `java -cp out ScreenTest` | Form validation, result tables and clearing stale predictions |

The “Real training pending” message in `TrainingWorkflowTest` refers only to that test’s simulated forest. `RandomForestTest` runs real training against the CSV.

`tests/Preview.java` supplies sample results for `ScreenTest`. Launch `UserInterface` to use the trained classifier.

## Dataset and evaluation

Source: [Student Performance Dataset on Kaggle](https://www.kaggle.com/datasets/kundanbedmutha/student-performance-dataset). The included CSV contains 25,000 rows. Removing exact duplicates leaves 15,000 distinct student records.

The recorded final grade supplies the target category. A and B map to High, C and D to Medium, and E and F to Low. The classifier excludes student ID, final grade, subject scores and overall score from its inputs.

A stratified split with seed 42 reserves 12,000 records for training and 3,000 for evaluation. Missing-value replacements are learned from the training set. The five-tree forest achieved **80.53% accuracy** on the held-out records, above the project's 70% target.

The estimates and comparisons describe patterns in this dataset. They cannot establish that changing one habit will cause a student's grade to improve.

## Repository guide

| Location | Contents |
| --- | --- |
| [code/](code/) | Java source, including [RandomForest.java](code/RandomForest.java), [DecisionTree.java](code/DecisionTree.java) and [TreeNode.java](code/TreeNode.java) |
| [tests/](tests/) | Unit and component tests and supporting test data |
| [data/](data/) | Student performance CSV |
| `out/` | Locally generated classes and saved model, excluded from Git |
