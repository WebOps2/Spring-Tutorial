# JPA Extension Workbook

Build on your existing project-management API, one feature at a time. This is an
exercise guide, not a completed implementation. Try each step before asking for
a hint or a code review.

Projects, tasks, comments, tags, and subtasks are your starting point. You do not
need to rebuild them. The first exercises focus on the repository queries from
section 6 of `JPA_PRACTICE_PROJECT.md`, then introduce more relationships.

## How to work through each exercise

1. Write the business rule in plain English.
2. Sketch the tables and identify where any foreign key belongs.
3. Implement the repository operation first, then the service, mapper, and controller.
4. Test through HTTPie and inspect the stored rows in DBeaver.
5. Explain why it works before moving on.

Use your existing UUID IDs, DTOs, exception handling, and `jakarta.persistence`
imports. Create tasks through projects; use the existing parent task when creating
a subtask. You do not need to introduce another task-creation path.

Each endpoint below is a proposed contract. Reuse or extend an existing endpoint
where it fits. Query parameters filter a GET request; they do not belong in its body.

## 1. Find tasks by status and priority

**Feature:** View a project's tasks with a selected status or priority.

Examples:

```http
GET /api/v1/projects/{projectId}/tasks?status=OPEN
GET /api/v1/projects/{projectId}/tasks?priority=HIGH
GET /api/v1/projects/{projectId}/tasks?status=OPEN&priority=HIGH
```

### Build it

- [ ] Create at least four tasks with different status/priority combinations.
- [ ] Start with the priority filter alone.
- [ ] Add a derived repository query that filters by both project ID and priority.
- [ ] Call it from your project service and return task DTOs.
- [ ] Read the priority from an optional controller query parameter.
- [ ] Repeat for status, then support both filters together.
- [ ] Keep the existing behavior when neither filter is supplied.

**Hints:** Derived queries use Java property names. Look up the keywords `And`
and nested property paths. Your status values are currently `OPEN` and `COMPLETE`.

Decide whether the list includes all matching tasks or only top-level tasks.
For a top-level list, include the condition that `parent` is null. A direct subtask
list should instead be scoped to the specified parent. Document your choice.

### Check your work

- A HIGH task in another project must not appear.
- A valid filter with no matches returns an empty collection.
- An unknown project should follow your API's not-found behavior.
- An invalid enum value should produce a client error, not a successful empty result.

**Explain:** How does Spring know which field `priority` refers to? Why must your
query include the project ID even though the controller URL already contains it?

## 2. Search titles and filter by due-date range

**Feature:** Find tasks by part of their title or by a date interval.

```http
GET /api/v1/projects/{projectId}/tasks?title=login
GET /api/v1/projects/{projectId}/tasks?dueFrom=2027-01-01&dueTo=2027-01-31
```

### Build it

- [ ] Add case-insensitive partial title search.
- [ ] Add an inclusive due-date range using `LocalDate` parameters.
- [ ] Validate that the start date is not after the end date.
- [ ] Choose a clear rule for a request that supplies only one date boundary.
- [ ] Keep results scoped to the project.

**Hints:** Investigate `ContainingIgnoreCase`, `Between`,
`GreaterThanEqual`, and `LessThanEqual`. These are repository keyword clues,
not methods to copy without considering the rest of your conditions.

### Check your work

- `login` matches both `Build Login Form` and `Fix login validation`.
- Tasks due exactly on either boundary are included.
- Tasks with a null due date do not match a date-range filter.
- An invalid date range returns a useful client error.

**Explain:** What is the difference between matching an exact title and matching
part of one? Does a filter change any stored task data?

## 3. Build an overdue-task report with JPQL

**Feature:** Find unfinished tasks whose due date has passed.

Define overdue as `dueDate < today` and `status != COMPLETE`. A task due today is
not overdue under this rule. Include subtasks in this report so overdue children
are visible even when their parents are not overdue.

```http
GET /api/v1/projects/{projectId}/tasks/overdue
```

### Build it

- [ ] Implement the query using a derived method first.
- [ ] Rewrite the same conditions using `@Query` and named parameters.
- [ ] Pass today's date from the service, using a consistent application timezone.
- [ ] Return the earliest due tasks first.
- [ ] Compare the results of the two query approaches, then keep one implementation.

**Hints:** JPQL queries entity names and Java properties, rather than database
table and column names. For example, think `Task` and `dueDate`, not `tasks`
and `due_date`. You can navigate through `task.project.id` in JPQL.

### Check your work

Create tasks due yesterday, today, and tomorrow, plus a completed task due
yesterday and a task without a due date. Only the unfinished task due yesterday
should match. Repeat with another project to check isolation.

**Explain:** Why does a completed task with a past due date not belong in this report?
When is a readable JPQL query preferable to a long derived method name?

## 4. Add pagination and sorting

**Feature:** Retrieve a small page instead of every matching task.

```http
GET /api/v1/projects/{projectId}/tasks?page=0&size=5&sort=createdAt,desc
```

### Build it

- [ ] Add `Pageable` to the repository query and return `Page<Task>`.
- [ ] Accept pagination parameters at the controller boundary.
- [ ] Map the page's entities to DTOs while keeping pagination metadata.
- [ ] Set a sensible default size and maximum allowed size.
- [ ] Use a deterministic order; add ID as a tie-breaker when sort values match.

**Hints:** Spring page numbers start at zero. `Page.map(...)` transforms page
content. A DTO that represents the page explicitly can contain `content`,
`page`, `size`, `totalElements`, and `totalPages`.

### Check your work

Create 12 matching tasks. With size 5, pages 0, 1, and 2 should contain 5, 5,
and 2 tasks. A later page is empty. Filters must still affect the totals.

**Explain:** Why can pagination be more efficient than fetching every row and
then slicing a Java list? What does `Page` tell you that `List` does not?

## 5. Add users and task assignments

**Feature:** Assign one user to a task. A user can have many assigned tasks.

```text
User 1 ───── many Tasks

app_users: id, display_name, email
tasks: existing columns + assignee_id (nullable foreign key)
```

### Build it

- [ ] Create an `AppUser` entity with a unique email. Use `app_users` as its table.
- [ ] Decide which side stores the foreign key before choosing annotations.
- [ ] Add an optional assignee to `Task` and a collection of assigned tasks to the user.
- [ ] Add helper methods to keep both Java sides consistent when assigning,
      unassigning, or changing the assignee.
- [ ] Add user creation, task assignment, and task unassignment operations.
- [ ] Query a user's assigned tasks, then their unfinished overdue tasks.
- [ ] Keep a subtask's assignee independent of its parent's unless explicitly assigned.

Possible contracts:

```http
POST   /api/v1/users
PUT    /api/v1/tasks/{taskId}/assignee/{userId}
DELETE /api/v1/tasks/{taskId}/assignee
GET    /api/v1/users/{userId}/tasks
```

### Check your work

A task may be unassigned. Assigning it to a different user removes it from the
old user's collection. Deleting a task must not delete the user. For this exercise,
reject deletion of a user who still has assigned tasks.

**Explain:** Why is this many-to-one rather than many-to-many? Why is
`CascadeType.REMOVE` from a task to its assignee inappropriate here?

## 6. Find tasks by tag and count project work

**Feature:** Query across your existing relationships and build a summary.

```http
GET /api/v1/projects/{projectId}/tasks?tag=backend
GET /api/v1/projects/{projectId}/summary
```

### Build it

- [ ] Write a JPQL query that joins a task's tags and filters by tag name and project.
- [ ] Extend it to match any of several supplied tag names.
- [ ] Ensure a task matching two requested tags appears once.
- [ ] Count project tasks grouped by status, returning a small summary DTO.
- [ ] Decide whether the summary counts all tasks or only top-level tasks.

**Hints:** Investigate `JOIN`, `DISTINCT`, `COUNT`, `GROUP BY`, and DTO/interface
projections. Count through database queries rather than loading every task merely
to count it. Keep aggregation separate from queries that fetch child collections.

### Check your work

A task tagged both `backend` and `urgent` should appear once when searching for
either tag. Tags belonging only to another project's tasks must not leak results.
Document whether an empty project summary includes zero counts for each status.

**Explain:** How can joining a collection produce duplicate task rows? Why can
database aggregation be preferable to counting fully loaded entities?

## 7. Combine optional filters with Specifications

**Feature:** Support combinations without creating a repository method for every case.

```http
GET /api/v1/projects/{projectId}/tasks?status=OPEN&priority=HIGH&title=login&page=0&size=10
```

### Build it

- [ ] Add `JpaSpecificationExecutor<Task>` to the task repository.
- [ ] Build small specifications for project, status, priority, title, assignee,
      and due-date boundaries as those features become available.
- [ ] Always apply the project restriction; add other conditions only when supplied.
- [ ] Combine supplied filters with AND and preserve pagination.
- [ ] Support an explicit top-level-only filter using the `parent` relationship.

**Hints:** Start with scalar fields before adding collection joins. Do not put
controller request handling in the repository. For tag joins, revisit duplicate
rows and correct page totals.

### Check your work

Try no optional filters, each filter alone, three filters together, and a
combination with no matches. An OPEN/HIGH task in another project must stay excluded.

**Explain:** Why not create a method for every possible filter combination?
What does each individual specification contribute to the query?

## 8. Record task status history

**Feature:** Keep a record whenever a task changes status.

```text
Task 1 ───── many TaskStatusHistory entries

task_status_history:
id, task_id, previous_status, new_status, changed_at, changed_by_id
```

### Build it

- [ ] Create the history entity and a required task relationship.
- [ ] Reference the user who made the change; decide whether system changes allow no user.
- [ ] Write the task update and history entry in one service transaction.
- [ ] Only create an entry when the status actually changes.
- [ ] Add an endpoint that returns history ordered by change time.
- [ ] Decide whether deleting a task should delete its history or be rejected.

### Check your work

Changing OPEN to COMPLETE creates one entry. Editing only the title creates none.
A failed history write must not leave a committed status change without its history.
Check that relationship cascades agree with your chosen deletion rule.

**Explain:** Why do the task update and history insert belong in the same transaction?
Why must a history entry belong to a task while an assignee can exist independently?

## 9. Replace a simple many-to-many with a membership entity

**Feature:** Users join projects with a role and a joining time.

```text
Project 1 ───── many ProjectMemberships many ───── 1 AppUser

project_memberships:
id, project_id, user_id, role, joined_at
unique pair: (project_id, user_id)
```

### Build it

- [ ] Explain why a plain user/project join table is insufficient for role and joined time.
- [ ] Create `ProjectMembership` with two required many-to-one relationships.
- [ ] Prevent duplicate membership pairs with a database unique constraint.
- [ ] Add and remove members, and change a member's project role.
- [ ] Query a project's members and a user's projects.
- [ ] As a follow-up, allow task assignment only to a member of the task's project.

### Check your work

A user may have different roles in different projects. Removing a membership
must not delete its user or project. Reject removing a member with assigned tasks
in that project until those tasks are unassigned or reassigned.

**Explain:** How does this entity represent a many-to-many business relationship
using two many-to-one mappings? How is it different from your current tag mapping?

## 10. Investigate query count and lazy loading

**Feature:** Return the project/task hierarchy without unnecessary database queries.

### Build it

- [ ] Enable Hibernate SQL logging locally and request a list of projects.
- [ ] Count statements while mapping project tasks to DTOs.
- [ ] Repeat with more projects and compare the counts.
- [ ] Try an entity graph or fetch join for a specific response's required relationships.
- [ ] Keep lazy relationships that the endpoint does not need unloaded.
- [ ] Build DTOs inside a read-only service transaction; try disabling Open Session in View.

**Hints:** Do not switch every relationship to EAGER. Start with one collection.
For pagination, avoid fetching a collection in the same paged query: consider
paging IDs first and fetching the required graph separately. A recursive subtask
response needs an explicit fetching/depth plan; a fetch join of one level does not
automatically fetch an entire tree.

### Check your work

Compare actual SQL counts before and after. Returned task IDs must stay the same.
Make sure queries do not produce duplicate DTOs or incorrect page sizes.

**Explain:** What is the N+1 problem? Why does lazy loading need an available
persistence context, and why does LAZY alone not guarantee efficient queries?

## Review the relationship rules you have already learned

Use these as separate follow-up exercises, not prerequisites for the first filters:

- [ ] Removing a subtask deletes that task if that is the chosen business rule;
      confirm orphan removal is actually configured rather than assuming it is.
- [ ] Define what happens to descendants when a task or project is deleted.
- [ ] When a task is deleted, preserve shared tags and delete tags that have no
      tasks left, including when deletion comes through a project or subtree.
- [ ] Prevent self-parenting, cycles, and parent/child project mismatches.
- [ ] Return only top-level tasks at the project root and children under their parents.
- [ ] Review entity equality: two new tasks without IDs must not accidentally be
      treated as the same task by collection helper methods.

Check the persisted rows after flushing/reloading, not just the current Java lists.
For deletion, duplicate-connection, and rollback behavior, add focused integration
tests against an isolated database as you learn to write them. Avoid using your
only development database for automated tests.

## Suggested order and first assignment

Complete exercises 1–4 before adding more entities. Then do users and assignments,
tag queries, combined filters, history, memberships, and finally query optimization.

**Your next assignment:** implement HIGH-priority filtering for one project's tasks.
Create a HIGH task in each of two projects and prove that only the requested
project's matching task is returned. Start with the repository method; ask for a
review when you have attempted it.

## References to consult when stuck

- [Spring Data JPA query methods](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)
- [Repository query details, paging, and sorting](https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html)
- [Spring Data JPA Specifications](https://docs.spring.io/spring-data/jpa/reference/jpa/specifications.html)
- [Hibernate ORM user guide](https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html)
