Инструкция для запуска приложения 
1. Перейти в \ProjectTasks 
2. Собрать докер образ  командой docker build -t task-project-app .
3. Запустить контейнер командой docker run -d -p 8086:8086 --name task-project-app task-project-app 
4. Для тестирование API в папке с проектом есть коллекция Postman или TestTask.http для IDEA 
