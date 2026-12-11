package edu.sustech.xiangqi.model;

public class userField {
    private String name = new String();
    private int password = 123456;
    public userField(String name,int password){
        this.name = name;
        this.password = password;
    }
    public String getName(){
        return name;
    }
    public int getPassword(){
        return password;
    }
    public void setName(String Name){
        name = Name;
    }
}
