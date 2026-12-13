package io.daobab.demo.dao.procedure;

import io.daobab.model.ProcedureParameters;

public class SomeIn extends ProcedureParameters {


    public SomeIn(String test, Integer age) {
        //two parameters, specified below: passing the columns to super() as well specified each of them twice
        super(2);
        specifyValue(1, "test", String.class);
        specifyValue(2, "age", Integer.class);
        setTest(test);
        setAge(age);

    }

    public String getTest() {
        return getValue("test");
    }

    public void setTest(String test) {
        setValue(1, test);
    }

    public Integer getAge() {
        return getValue("age");
    }


    public void setAge(Integer age) {
        setValue(2, age);
    }
}
