package com.database.engine.plans;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.database.engine.expression.AggregateSpec;
import com.database.engine.expression.AutoJoinBuilder;
import com.database.engine.expression.OrderBySpec;
import com.database.engine.meta.ConstraintMetaManager;
import com.database.engine.model.Database;
import com.database.engine.model.QueryContext;
import com.database.engine.stage.AggregateStage;
import com.database.engine.stage.GroupByStage;
import com.database.engine.stage.JoinStage;
import com.database.engine.stage.OrderByStage;
import com.database.engine.stage.ProjectionStage;
import com.database.engine.stage.WhereStage;

public class AnalyticsPlans {

    private static List<String> joinedSchema(Database db) throws IOException {

        List<String> schema = new ArrayList<>();

        schema.addAll(
            QueryContext.AddUniqueSchema(
                db.getColumns("employee"), "employee"
            )
        );
        schema.addAll(
            QueryContext.AddUniqueSchema(
                db.getColumns("department"), "department"
            )
        );
        schema.addAll(
            QueryContext.AddUniqueSchema(
                db.getColumns("company"), "company"
            )
        );

        return schema;
    }

    private static JoinStage autoJoin(Database db, String... tables) throws IOException {

        ConstraintMetaManager meta = db.getConstraintMeta();

        return AutoJoinBuilder.build(
            db,
            meta.load(),
            List.of(tables)
        );
    }

    public static QueryPlan companyWithHighestSalary(Database db)
        throws IOException {

        JoinStage joinStage =
            autoJoin(db, "employee", "department", "company");

        return new QueryPlan()
            .from("employee")
            .addStage(joinStage)
            .addStage(
                new GroupByStage(List.of("company.name"))
            )
            .addStage(
                new AggregateStage(List.of(
                    new AggregateSpec(
                        AggregateSpec.Type.MAX,
                        "employee.salary",
                        "MAX"
                    )
                ))
            )
            .addStage(
                new OrderByStage(
                    new OrderBySpec(
                        List.of(
                            new OrderBySpec.OrderColumn("MAX", false)
                        )
                    )
                )
            );
    }


    public static QueryPlan avgSalaryPerCompany(Database db)
        throws IOException {

        JoinStage joinStage =
            autoJoin(db, "employee", "department", "company");

        return new QueryPlan()
            .from("employee")
            .addStage(joinStage)
            .addStage(
                new GroupByStage(List.of("company.name"))
            )
            .addStage(
                new AggregateStage(List.of(
                    new AggregateSpec(
                        AggregateSpec.Type.AVG,
                        "employee.salary",
                        "AVG"
                    )
                ))
            )
            .addStage(
                new OrderByStage(
                    new OrderBySpec(
                        List.of(
                            new OrderBySpec.OrderColumn("AVG", false)
                        )
                    )
                )
            );
    }

    public static QueryPlan totalSalaryByCompany(
            Database db,
            String companyName
    ) throws IOException {

        JoinStage joinStage =
            autoJoin(db, "employee", "department", "company");

        List<String> schema = joinedSchema(db);

        return new QueryPlan()
            .from("employee")
            .addStage(joinStage)
            .addStage(
                new WhereStage(
                    db.queries().equals(
                        "company.name",
                        companyName,
                        schema
                    )
                )
            )
            .addStage(
                new GroupByStage(List.of("company.name"))
            )
            .addStage(
                new AggregateStage(List.of(
                    new AggregateSpec(
                        AggregateSpec.Type.SUM,
                        "employee.salary",
                        "SUM"
                    )
                ))
            )
            .addStage(
                new OrderByStage(
                    new OrderBySpec(
                        List.of(
                            new OrderBySpec.OrderColumn("SUM", false)
                        )
                    )
                )
            );
    }


    public static QueryPlan companySpendMaximumMoneyInDepartment(
            Database db
    ) throws IOException {

        JoinStage joinStage =
            autoJoin(db, "employee", "department", "company");

        return new QueryPlan()
            .from("employee")
            .addStage(joinStage)
            .addStage(
                new GroupByStage(
                    List.of("department.name", "company.name")
                )
            )
            .addStage(
                new AggregateStage(List.of(
                    new AggregateSpec(
                        AggregateSpec.Type.SUM,
                        "employee.salary",
                        "SUM"
                    )
                ))
            )
            .addStage(
                new ProjectionStage(
                    List.of("company.name", "department.name", "SUM")
                )
            )
            .addStage(
                new OrderByStage(
                    new OrderBySpec(
                        List.of(
                            new OrderBySpec.OrderColumn("SUM", false)
                        )
                    )
                )
            );
    }

    public static QueryPlan whichDepartmentSpendsMaximum(
            Database db
    ) throws IOException {

        JoinStage joinStage =
            autoJoin(db, "employee", "department", "company");

        return new QueryPlan()
            .from("employee")
            .addStage(joinStage)
            .addStage(
                new GroupByStage(
                    List.of("department.name", "company.name")
                )
            )
            .addStage(
                new AggregateStage(List.of(
                    new AggregateSpec(
                        AggregateSpec.Type.SUM,
                        "employee.salary",
                        "SUM"
                    )
                ))
            )
            .addStage(
                new ProjectionStage(
                    List.of("company.name", "department.name", "SUM")
                )
            )
            .addStage(
                new OrderByStage(
                    new OrderBySpec(
                        List.of(
                            new OrderBySpec.OrderColumn("SUM", false)
                        )
                    )
                )
            );
    }

}