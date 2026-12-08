package eu.koboo.en2do.test.issue;

import eu.koboo.en2do.repository.Collection;
import eu.koboo.en2do.repository.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Separate repository, because the bug already prevents the creation of the repository.
 */
@Collection("issue_model_is_true_repository")
public interface IssueModelIsTrueRepository extends Repository<IssueModel, UUID> {

    List<IssueModel> findManyByResolvedIsTrueAndTitleAndAuthor(String title, String author);
}
