package eu.koboo.en2do.test.issue;

import eu.koboo.en2do.repository.Repository;
import eu.koboo.en2do.test.RepositoryTest;
import eu.koboo.en2do.test.TestMongoManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every test reproduces one bug and asserts the correct behavior.
 * A test fails as long as its bug exists.
 */
public class IssueModelTest extends RepositoryTest<IssueModel, UUID, IssueModelRepository> {

    @Override
    public Class<IssueModelRepository> repositoryClass() {
        return IssueModelRepository.class;
    }

    @BeforeEach
    public void cleanUpRepository() {
        assertTrue(repository.deleteAll());
    }

    /**
     * Bug: The third filter reads the parameter of the second filter,
     * because "Between" consumes two parameters. "severity" is compared to "priority".
     */
    @Test
    public void betweenFollowedByTwoFiltersUsesCorrectParameters() {
        IssueModel expected = createIssue("expected");
        expected.setScore(5);
        expected.setPriority(1);
        expected.setSeverity(2);
        assertTrue(repository.save(expected));

        IssueModel wrongSeverity = createIssue("wrongSeverity");
        wrongSeverity.setScore(5);
        wrongSeverity.setPriority(1);
        wrongSeverity.setSeverity(1);
        assertTrue(repository.save(wrongSeverity));

        assertTitles(repository.findManyByScoreBetweenAndPriorityAndSeverity(0, 10, 1, 2), "expected");
    }

    /**
     * Bug: Same wrong parameter index, but "IsTrue" consumes no parameter.
     * The index is too high and the creation of the repository fails.
     */
    @Test
    public void isTrueFollowedByTwoFiltersUsesCorrectParameters() {
        IssueModelIsTrueRepository isTrueRepository = TestMongoManager.MANAGER.create(IssueModelIsTrueRepository.class);
        try {
            assertTrue(isTrueRepository.deleteAll());
            saveResolvedIssue(isTrueRepository, "expected", "Ann", true);
            saveResolvedIssue(isTrueRepository, "expected", "Ann", false);
            saveResolvedIssue(isTrueRepository, "expected", "Lee", true);
            saveResolvedIssue(isTrueRepository, "other", "Ann", true);

            List<IssueModel> issues = isTrueRepository.findManyByResolvedIsTrueAndTitleAndAuthor("expected", "Ann");
            assertEquals(1, issues.size());
            assertTrue(issues.get(0).isResolved());
            assertEquals("expected", issues.get(0).getTitle());
            assertEquals("Ann", issues.get(0).getAuthor());
        } finally {
            isTrueRepository.drop();
        }
    }

    /**
     * Bug: "ListEmpty" is inverted and returns the entities with a filled list.
     * The number of empty and filled lists must differ, otherwise the result size hides the bug.
     */
    @Test
    public void listEmptyReturnsOnlyEmptyLists() {
        saveLabeledIssue("empty1", List.of());
        saveLabeledIssue("empty2", List.of());
        saveLabeledIssue("filled", List.of("bug"));

        assertTitles(repository.findManyByLabelsListEmpty(), "empty1", "empty2");
    }

    /**
     * Bug: "NotListEmpty" negates the inverted filter and returns the entities with an empty list.
     */
    @Test
    public void notListEmptyReturnsOnlyFilledLists() {
        saveLabeledIssue("empty1", List.of());
        saveLabeledIssue("empty2", List.of());
        saveLabeledIssue("filled", List.of("bug"));

        assertTitles(repository.findManyByLabelsNotListEmpty(), "filled");
    }

    /**
     * Bug: The parser matches the keyword "Between" before "BetweenEq" and searches a field named "eq".
     * The creation of the repository fails.
     */
    @Test
    public void betweenEqIncludesBounds() {
        IssueModelBetweenEqRepository betweenEqRepository = TestMongoManager.MANAGER.create(IssueModelBetweenEqRepository.class);
        try {
            assertTrue(betweenEqRepository.deleteAll());
            for (int score = 0; score <= 4; score++) {
                IssueModel issue = createIssue("score" + score);
                issue.setScore(score);
                assertTrue(betweenEqRepository.save(issue));
            }

            assertTitles(betweenEqRepository.findManyByScoreBetweenEq(1, 3), "score1", "score2", "score3");
        } finally {
            betweenEqRepository.drop();
        }
    }

    /**
     * Bug: "Contains" does not escape the input. An open bracket is an invalid regex and throws an exception.
     */
    @Test
    public void containsTreatsInputAsPlainText() {
        assertTrue(repository.save(createIssue("Crash (login)")));
        assertTrue(repository.save(createIssue("Crash login")));

        assertTitles(repository.findManyByTitleContains("(login"), "Crash (login)");
    }

    /**
     * Bug: "Ign" does not escape the input. The input ".*" matches every title.
     */
    @Test
    public void equalsIgnoreCaseTreatsInputAsPlainText() {
        assertTrue(repository.save(createIssue("Crash")));
        assertTrue(repository.save(createIssue(".*")));

        assertTitles(repository.findManyByTitleIgn(".*"), ".*");
    }

    private IssueModel createIssue(String title) {
        IssueModel issue = new IssueModel();
        issue.setUniqueId(UUID.randomUUID());
        issue.setTitle(title);
        return issue;
    }

    private void saveResolvedIssue(Repository<IssueModel, UUID> targetRepository,
                                   String title, String author, boolean resolved) {
        IssueModel issue = createIssue(title);
        issue.setAuthor(author);
        issue.setResolved(resolved);
        assertTrue(targetRepository.save(issue));
    }

    private void saveLabeledIssue(String title, List<String> labels) {
        IssueModel issue = createIssue(title);
        issue.setLabels(labels);
        assertTrue(repository.save(issue));
    }

    private void assertTitles(List<IssueModel> issues, String... expectedTitles) {
        Set<String> titles = issues.stream()
            .map(IssueModel::getTitle)
            .collect(Collectors.toSet());
        assertEquals(Set.of(expectedTitles), titles);
        assertEquals(expectedTitles.length, issues.size());
    }
}
