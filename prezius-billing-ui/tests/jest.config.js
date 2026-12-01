'use strict';
globalThis.ngJest = {
  skipNgcc: true
};
module.exports = {
  preset: 'jest-preset-angular',
  setupFilesAfterEnv: ['<rootDir>/tests/setup-jest.ts'],
  coverageDirectory: '<rootDir>/coverage/sonarQube',
  collectCoverageFrom: ['<rootDir>/src/**/*.ts'],
  testResultsProcessor: 'jest-sonar-reporter',
  globalSetup: '<rootDir>/tests/global-setup-jest.js',
  roots: ['src'],
  prettierPath: null, // prettier 3 does not yet work with jest and inline snapshots
  collectCoverage: true,
  coveragePathIgnorePatterns: ['/node_modules/', '/tests/'],
  // ESM-aware: don't transform .mjs, let Jest load them natively
  transformIgnorePatterns: ['node_modules/(?!(@quadrel-enterprise-ui/auth|@angular/common/locales|.*\\.mjs$))']
};
