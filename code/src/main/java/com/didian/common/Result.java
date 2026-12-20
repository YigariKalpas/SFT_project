package com.didian.common;
public class Result<T> { public int code; public String msg; public T data;
 public static <T> Result<T> ok(T d){ Result<T> r=new Result<>(); r.code=1; r.msg="success"; r.data=d; return r; }
 public static <T> Result<T> fail(int c,String m){ return fail(c,m,null); }
 public static <T> Result<T> fail(int c,String m,T d){ Result<T> r=new Result<>(); r.code=c; r.msg=m; r.data=d; return r; } }
