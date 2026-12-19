module.exports = {
  preset: 'jest-preset-angular',
  setupFilesAfterEnv: ['<rootDir>/setup-jest.ts'],
  testEnvironment: 'jsdom',
  testMatch: ['<rootDir>/src/**/*.spec.ts'],
  collectCoverageFrom: [
    'src/app/core/**/*.ts',
    'src/app/shared/utils/**/*.ts',
    '!src/app/**/*.model.ts',
  ],
  coverageDirectory: 'coverage',
};
