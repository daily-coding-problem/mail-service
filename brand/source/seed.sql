-- Sample problems for the banner run, loaded after the api-service's schema.sql. The statements are our own wording.

-- The api-service keeps a problem's lists in these three tables, which its schema.sql does not create.
CREATE TABLE problem_topics (problem_id BIGINT NOT NULL REFERENCES leetcode.problems (id), topics VARCHAR(255));
CREATE TABLE problem_companies (problem_id BIGINT NOT NULL REFERENCES leetcode.problems (id), companies VARCHAR(255));
CREATE TABLE problem_hints (problem_id BIGINT NOT NULL REFERENCES leetcode.problems (id), hints VARCHAR(255));

INSERT INTO leetcode.problems (question_id, title, slug, difficulty, link, solution, content) VALUES
(1, 'Two Sum', 'two-sum', 'Easy', 'https://leetcode.com/problems/two-sum', '',
 '<p>You are given a list of integers <code>nums</code> and an integer <code>target</code>. Return the <strong>positions of two numbers</strong> that add up to <code>target</code>.</p><p>Exactly one pair works, and you may not use the same element twice.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums = [2,7,11,15], target = 9</code></p><p><strong>Output:</strong> <code>[0,1]</code></p><p><strong>Explanation:</strong> <code>nums[0] + nums[1]</code> is <code>9</code>.</p>'),
(88, 'Merge Sorted Array', 'merge-sorted-array', 'Easy', 'https://leetcode.com/problems/merge-sorted-array', '',
 '<p>You are given two lists of integers, <code>nums1</code> and <code>nums2</code>, each sorted from smallest to largest. Merge <code>nums2</code> into <code>nums1</code> so that <code>nums1</code> stays sorted.</p><p><code>nums1</code> has <strong>enough empty places at its end</strong> to hold every number of <code>nums2</code>.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums1 = [1,2,3,0,0,0], nums2 = [2,5,6]</code></p><p><strong>Output:</strong> <code>[1,2,2,3,5,6]</code></p>'),
(20, 'Valid Parentheses', 'valid-parentheses', 'Easy', 'https://leetcode.com/problems/valid-parentheses', '',
 '<p>You are given a string <code>s</code> made only of the characters <code>()[]{}</code>. Decide whether <strong>every bracket is closed</strong> by the same kind of bracket, in the right order.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>s = "([]){}"</code></p><p><strong>Output:</strong> <code>true</code></p><p><strong>Input:</strong> <code>s = "(]"</code></p><p><strong>Output:</strong> <code>false</code></p>'),
(704, 'Binary Search', 'binary-search', 'Easy', 'https://leetcode.com/problems/binary-search', '',
 '<p>You are given a sorted list of integers <code>nums</code> and an integer <code>target</code>. Return the position of <code>target</code>, or <code>-1</code> if it is not there.</p><p>Your solution must take <strong>logarithmic time</strong>.</p><p><strong>Example:</strong></p><p><strong>Input:</strong> <code>nums = [-1,0,3,5,9,12], target = 9</code></p><p><strong>Output:</strong> <code>4</code></p>');
