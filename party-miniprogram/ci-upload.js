// Uploads this mini-program as a development version via WeChat's official
// miniprogram-ci. Run by GitHub Actions; the private key comes from the
// WX_UPLOAD_PRIVATE_KEY repository secret and is written to a temp file
// by the workflow, never committed.
const ci = require('miniprogram-ci');
const path = require('path');

(async () => {
  const project = new ci.Project({
    appid: 'wx7b8e116f735a350d',
    type: 'miniProgram',
    projectPath: __dirname,
    privateKeyPath: process.env.WX_PRIVATE_KEY_PATH,
    ignores: ['node_modules/**/*', 'ci-upload.js', 'package.json', 'package-lock.json'],
  });
  const version = process.env.WX_VERSION || '1.0.0';
  const desc = process.env.WX_DESC || '酒桌派对自动上传';
  const result = await ci.upload({
    project,
    version,
    desc,
    setting: { es6: true, minify: true },
    onProgressUpdate: (info) => {
      if (info && info.message) console.log(info.message);
    },
  });
  console.log('upload ok', JSON.stringify(result));
})().catch((err) => {
  console.error('upload failed', err);
  process.exit(1);
});
