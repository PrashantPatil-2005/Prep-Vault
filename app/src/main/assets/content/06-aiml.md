# AI/ML
## Supervised, unsupervised, reinforcement
Supervised learns from labels, unsupervised finds structure, reinforcement learns from rewards.
- Classification and regression are supervised
- Clustering and dimensionality reduction are unsupervised
- Self-supervised makes labels from the data itself

## Bias vs variance
Bias is error from a model too simple; variance is error from a model too sensitive to its training data.
- Underfitting: high bias
- Overfitting: high variance
- More data mainly helps variance

## Overfitting and how to prevent it
The model learns noise, so training score is high and new-data score is low.
- More data or augmentation
- Regularisation, dropout, early stopping
- Simpler model

## Train, validation, test and cross-validation
Fit on train, tune on validation, report once on test.
- K-fold rotates the validation part
- Leakage from test into training gives false confidence
- Split time series by time

## L1 vs L2 regularisation
Both penalise large weights; L1 can drive weights to exactly zero, L2 shrinks them smoothly.
- L1 acts as feature selection
- L2 spreads weight across correlated features
- Strength is a tuned hyperparameter

## Feature scaling
Put features on comparable ranges so distance and gradient methods behave.
- Standardisation: zero mean, unit variance
- Min-max: scale to a range
- Tree models do not need it; fit the scaler on train only

## Precision, recall and F1
Precision: how many predicted positives were right. Recall: how many real positives were found. F1 balances them.
- Accuracy misleads on imbalanced data
- Favour recall when misses are costly, precision when false alarms are
- ROC-AUC and PR curves compare thresholds

## Linear vs logistic regression
Linear predicts a number; logistic predicts the probability of a class using the sigmoid.
- Linear uses squared error
- Logistic uses cross-entropy
- Logistic regression has a linear decision boundary

## Gradient descent
Repeatedly step the parameters against the gradient of the loss.
- Learning rate too high diverges, too low is slow
- Batch, mini-batch and stochastic variants
- Momentum and Adam speed up convergence

## Decision trees, random forest, boosting
A forest averages many independent trees; boosting adds trees that each correct the previous errors.
- Single trees overfit easily
- Bagging mainly reduces variance
- Boosting mainly reduces bias and can overfit

## KNN, K-means and PCA
KNN classifies by neighbours, K-means groups into K clusters, PCA projects onto directions of greatest variance.
- KNN is supervised and slow at prediction
- K-means depends on initialisation and choice of K
- PCA is unsupervised and needs scaled features

## Neural networks and activations
Layers of weighted sums with non-linear activations; without non-linearity they collapse to a linear model.
- ReLU is the usual hidden activation
- Softmax gives class probabilities at the output
- Backpropagation applies the chain rule

## Vanishing and exploding gradients
Gradients shrink or grow as they pass back through many layers.
- ReLU, careful initialisation and normalisation help
- Residual connections give gradients a short path
- Gradient clipping limits explosions

## CNN and RNN
CNNs share filters across space for images; RNNs carry a hidden state across a sequence.
- Convolution plus pooling builds up features
- LSTM and GRU ease long-range dependencies
- Transfer learning reuses pretrained weights

## Transformers and attention
Self-attention lets every token weigh every other token, processed in parallel.
- Query, key and value vectors give the weights
- Positional information must be added
- Basis of modern language models

## LLMs, embeddings and RAG
RAG retrieves relevant text and gives it to the model so answers are grounded in it.
- Embeddings place similar meanings close together
- Chunking and retrieval quality decide results
- Reduces but does not eliminate hallucination

## Fine-tuning vs prompting vs RAG
Prompting changes instructions, RAG adds knowledge, fine-tuning changes the model's behaviour.
- Try prompting first
- RAG suits changing facts
- Fine-tuning suits consistent style or task format
