package eu.koboo.en2do.test.issue;

import eu.koboo.en2do.repository.Collection;
import eu.koboo.en2do.repository.Repository;

import java.util.List;
import java.util.UUID;

@Collection("issue_model_repository")
public interface IssueModelRepository extends Repository<IssueModel, UUID> {

    List<IssueModel> findManyByScoreBetweenAndPriorityAndSeverity(double from, double to, int priority, int severity);

    List<IssueModel> findManyByLabelsListEmpty();

    List<IssueModel> findManyByLabelsNotListEmpty();

    List<IssueModel> findManyByTitleContains(String part);

    List<IssueModel> findManyByTitleIgn(String title);
}
