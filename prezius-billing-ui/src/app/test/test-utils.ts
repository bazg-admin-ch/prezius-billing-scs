import * as path from 'path';

export function readJsonFile(fileName: string): any {
  const mockResponsePath = path.join(
    __dirname,
    '../../../../prezius-billing-service/src/test/resources/rest-bodies/' + fileName
  );
  return JSON.parse(JSON.stringify(require(mockResponsePath)));
  // is needed to return a copy of the json, to prevent unwanted modifications of the file itself
}
