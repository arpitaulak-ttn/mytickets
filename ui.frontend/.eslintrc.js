module.exports = {
    env: {
        browser: true,
        es2021: true
    },
    extends: [
        'eslint:recommended'
    ],
    parserOptions: {
        ecmaVersion: 2021,
        sourceType: 'module'
    },
    rules: {
        'curly': 1,
        'ordered-imports': [0],
        'object-literal-sort-keys': [0],
        'max-len': [1, 120],
        'new-parens': 1,
        'no-bitwise': 1,
        'no-cond-assign': 1,
        'no-trailing-spaces': 0,
        'eol-last': 1,
        'func-style': ['error', 'declaration', { 'allowArrowFunctions': true }],
        'semi': 1,
        'no-var': 0
    }
};
