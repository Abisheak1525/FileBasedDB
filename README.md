## Getting Started

Welcome to the VS Code Java world. Here is a guideline to help you get started to write Java code in Visual Studio Code.

## Folder Structure

The workspace contains two folders by default, where:

- `src`: the folder to maintain sources
- `lib`: the folder to maintain dependencies

Meanwhile, the compiled output files will be generated in the `bin` folder by default.

> If you want to customize the folder structure, open `.vscode/settings.json` and update the related settings there.

## Dependency Management

The `JAVA PROJECTS` view allows you to manage your dependencies. More details can be found [here](https://github.com/microsoft/vscode-java-dependency#manage-dependencies).

## to replace tar file and restart tomcat
## home directory this it project root where pom file is
cd C:\Users\abish\Downloads\DataBase\DataBase
mvn clean package

cd C:\Users\abish\OneDrive\Desktop\Home\Apache\apache-tomcat-10.1.52\webapps
Remove-Item engine-1.0.0 -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item engine-1.0.0.war -Force -ErrorAction SilentlyContinue

Copy-Item C:\Users\abish\Downloads\DataBase\DataBase\target\engine-1.0.0.war .

cd ..\bin
.\shutdown.bat
.\startup.bat (if not runnning try)
.\catalina.bat run  

## report checking
curl -X POST http://localhost:8080/engine-1.0.0/query \
  -H "Content-Type: application/json" \
  -d '
  {
  "baseTable":"employee","tables":["employee","department","company"],
  "measures":[
    {"type":"SUM","column":"employee.salary","alias":"sum_employee.salary"}
  ],
  "dimensions":
  [
    {"column":"company.name"},
    {"column":"department.name"},
    {"column":"employee.name"}
  ],
  "filters":[
    {"column":"company.name","operator":"EQ","value":"Infosys","scope":"WHERE"},
    {"column":"department.name","operator":"EQ","value":"HR","scope":"WHERE"},
    {"column":"company.location","operator":"EQ","value":"Bangalore","scope":"WHERE"}
  ]
}
'