import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeBlogContent } from '../lib/blogContent.js';

test('HTML blog content is converted without exposing tags or executable markup', () => {
  const html = '<h2>News &amp; updates</h2><p><strong>Important</strong> text<br>next line</p><ul><li>First</li><li>Second</li></ul><script>alert(1)</script>';
  const result = normalizeBlogContent(html);

  assert.match(result, /## News & updates/);
  assert.match(result, /\*\*Important\*\* text/);
  assert.match(result, /next line/);
  assert.match(result, /• First/);
  assert.match(result, /• Second/);
  assert.doesNotMatch(result, /<\/?[a-z][^>]*>/i);
  assert.doesNotMatch(result, /alert\(1\)/);
});

test('Markdown blog content remains unchanged', () => {
  const markdown = '# Heading\n\n**Bold** paragraph';
  assert.equal(normalizeBlogContent(markdown), markdown);
});

test('HTML entities are decoded safely', () => {
  assert.equal(normalizeBlogContent('<p>&lt;script&gt; &quot;hello&quot; &#x1F680;</p>'), '<script> "hello" 🚀');
});
