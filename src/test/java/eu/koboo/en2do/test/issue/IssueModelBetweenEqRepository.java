package eu.koboo.en2do.test.issue;

import eu.koboo.en2do.repository.Collection;
import eu.koboo.en2do.repository.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Separate repository, because the bug already prevents the creation of the repository.
 */
@Collection("issue_model_between_eq_repository")
public interface IssueModelBetweenEqRepository extends Repository<IssueModel, UUID> {

    List<IssueModel> findManyByScoreBetweenEq(double from, double to);
}
