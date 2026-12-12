public record TrainingExample(double[] features, Category label) {
    public TrainingExample {
        features = features.clone();
    }

    @Override
    public double[] features() {
        return features.clone();
    }

    public double feature(int index) {
        return features[index];
    }
}
