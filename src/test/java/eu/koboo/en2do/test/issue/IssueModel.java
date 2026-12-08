package eu.koboo.en2do.test.issue;

import eu.koboo.en2do.repository.entity.Id;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;
import java.util.UUID;

@Getter // lombok
@Setter // lombok
@NoArgsConstructor // lombok
@FieldDefaults(level = AccessLevel.PRIVATE) // lombok
@ToString // lombok
public class IssueModel {

    @Id // en2do
    UUID uniqueId;

    String title;
    String author;
    double score;
    int priority;
    int severity;
    boolean resolved;
    List<String> labels;
}
