-- Sample problems for the banner run, loaded after the api-service's schema.sql. The statements and hints are our own wording.
-- The api-service returns topics, companies and hints from these columns. A problem's email does not draw them, so neither does the banner.

INSERT INTO leetcode.problems (question_id, title, slug, difficulty, topics, companies, hints, link, solution, content) VALUES
(1, 'Two Sum', 'two-sum', 'Easy',
 ARRAY['Array', 'Hash Table'], ARRAY['Amazon', 'Google'],
 ARRAY['Keep each number you have seen, with its position, in a hash map.'],
 'https://leetcode.com/problems/two-sum', '',
 '<p>You are given a list of integers <code>nums</code> and an integer <code>target</code>. Return the <strong>positions of two numbers</strong> that add up to <code>target</code>.</p><p>Exactly one pair works, and you may not use the same element twice.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums = [2,7,11,15], target = 9</code></p><p><strong>Output:</strong> <code>[0,1]</code></p><p><strong>Explanation:</strong> <code>nums[0] + nums[1]</code> is <code>9</code>.</p>'),
(88, 'Merge Sorted Array', 'merge-sorted-array', 'Easy',
 ARRAY['Array', 'Two Pointers', 'Sorting'], ARRAY['Amazon', 'Microsoft'],
 ARRAY['Fill nums1 from its end, taking the larger number each time.'],
 'https://leetcode.com/problems/merge-sorted-array', '',
 '<p>You are given two lists of integers, <code>nums1</code> and <code>nums2</code>, each sorted from smallest to largest. Merge <code>nums2</code> into <code>nums1</code> so that <code>nums1</code> stays sorted.</p><p><code>nums1</code> has <strong>enough empty places at its end</strong> to hold every number of <code>nums2</code>.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums1 = [1,2,3,0,0,0], nums2 = [2,5,6]</code></p><p><strong>Output:</strong> <code>[1,2,2,3,5,6]</code></p>'),
(20, 'Valid Parentheses', 'valid-parentheses', 'Easy',
 ARRAY['String', 'Stack'], ARRAY['Amazon', 'Google'],
 ARRAY['Push each opening bracket on a stack and match it when a closing one comes.'],
 'https://leetcode.com/problems/valid-parentheses', '',
 '<p>You are given a string <code>s</code> made only of the characters <code>()[]{}</code>. Decide whether <strong>every bracket is closed</strong> by the same kind of bracket, in the right order.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>s = "([]){}"</code></p><p><strong>Output:</strong> <code>true</code></p><p><strong>Input:</strong> <code>s = "(]"</code></p><p><strong>Output:</strong> <code>false</code></p>'),
(704, 'Binary Search', 'binary-search', 'Easy',
 ARRAY['Array', 'Binary Search'], ARRAY['Amazon', 'Microsoft'],
 ARRAY['Compare the middle number with target and drop the half that cannot hold it.'],
 'https://leetcode.com/problems/binary-search', '',
 '<p>You are given a sorted list of integers <code>nums</code> and an integer <code>target</code>. Return the position of <code>target</code>, or <code>-1</code> if it is not there.</p><p>Your solution must take <strong>logarithmic time</strong>.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums = [-1,0,3,5,9,12], target = 9</code></p><p><strong>Output:</strong> <code>4</code></p>');
