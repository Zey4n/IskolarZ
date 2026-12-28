package com.example.data

import java.util.concurrent.ConcurrentHashMap

data class CourseInfo(
    val code: String,
    val name: String,
    val units: Double,
    val description: String,
    val prerequisites: String,
    val year: Int,             // 1 to 4
    val semester: String,      // "First Semester", "Second Semester", "Midyear"
    val category: String,      // "CMSC_MAJOR", "OTHER_MAJOR", "GE", "PE", "NSTP", "PI100"
    val isTrackSpecific: Boolean = false,
    val requiredTrack: String? = null // "Health Informatics" or "Statistical Computing"
) {
    val postrequisites: String
        get() = CurriculumData.getPostrequisites(code)
}

object CurriculumData {

    val REQUIRED_GES = listOf(
        CourseInfo("Wika 1", "Wika, Kultura at Lipunan", 3.0, "Exploration of the deep relationship between the Filipino language, culture, and society. Analytical study of how language acts as a tool for shaping cultural identity and societal institutions in the Philippines. Development of critical awareness regarding linguistic diversity and national unity is achieved through various readings and discussions.", "None", 0, "None", "GE"),
        CourseInfo("Comm 10", "Critical Perspectives in Communication", 3.0, "Examination of the theories, practices, and implications of human communication across various contexts. Critical frameworks are introduced for evaluating media, rhetoric, and interpersonal communication. Focus lies on sharpening analytical skills, media literacy, and public speaking abilities.", "None", 0, "None", "GE"),
        CourseInfo("Kas 1", "Kasaysayan", 3.0, "Comprehensive survey of Philippine history from the pre-colonial era to the contemporary period. Analysis focuses on the political, economic, social, and cultural forces that have shaped the Filipino nation. Students develop a critical perspective on historical narratives and their ongoing impact on current national issues.", "None", 0, "None", "GE"),
        CourseInfo("Ethics 1", "Ethics and Moral Reasoning for Everyday Life", 3.0, "Fundamental concepts, theories, and principles of moral philosophy are explored. Critical tools are provided to analyze contemporary ethical dilemmas in both personal and professional domains. Rigorous discussions foster ethical awareness, individual responsibility, and sound moral judgment.", "None", 0, "None", "GE"),
        CourseInfo("STS", "Science, Technology and Society", 3.0, "Investigation of the complex interactions between scientific progress, technological innovations, and societal development. Historical and contemporary case studies are examined to understand the ethical, political, and social dimensions of science. A critical, multidisciplinary perspective is cultivated on how technology shapes human values and the environment.", "None", 0, "None", "GE"),
        CourseInfo("Math 10", "Math, Culture and Society", 3.0, "Historical development, cultural significance, and practical applications of mathematics in human society. Technical calculations are transcended to analyze mathematical concepts through the lens of philosophy, art, and daily decision-making. Mathematics is appreciated not just as a set of rules, but as an essential tool for understanding the modern world.", "None", 0, "None", "GE")
    )

    val ELECTIVE_GES = listOf(
        CourseInfo("PhilArts 1", "Philippine Arts and Culture", 3.0, "Introduction to the rich diversity of Philippine artistic traditions and cultural expressions. Various art forms, including visual arts, music, literature, and performance, are studied in their historical and social contexts. Appreciation for national heritage is fostered while cultivating critical thinking regarding cultural preservation.", "None", 0, "None", "GE"),
        CourseInfo("SAS 1", "Self and Society", 3.0, "Dynamic relationship between individual identity and the broader social environment. Sociological, psychological, and philosophical theories are studied to understand how the self is shaped by culture, family, and social institutions. Self-reflection is encouraged to cultivate a critical perspective on one's role and responsibility within society.", "None", 0, "None", "GE"),
        CourseInfo("Science 10", "Probing the Physical World", 3.0, "Conceptual study of the physical sciences, including physics, chemistry, and earth science, tailored for non-majors. Scientific methods are emphasized to show how observations lead to fundamental laws governing the universe. Practical examples are utilized to critically analyze scientific issues and appreciate the relevance of physical science in daily life.", "None", 0, "None", "GE"),
        CourseInfo("Natural Science II", "Living Systems: Concepts and Dynamics", 3.0, "Comprehensive overview of biological systems, focusing on the concepts, processes, and dynamics of life. Themes such as genetics, cellular biology, evolution, and ecological interactions are explored across various environments. Scientific literacy and awareness of biodiversity, conservation, and biotechnology are cultivated.", "None", 0, "None", "GE"),
        CourseInfo("Arts 1", "Critical Perspectives in the Arts", 3.0, "Fundamental principles, terminologies, and methodologies used in art criticism and appreciation. Diverse artistic genres and media are analyzed to understand their aesthetic values and cultural significance. Development of critical viewing skills, creative expression, and intellectual engagement with the arts is emphasized.", "None", 0, "None", "GE")
    )

    val SPECIAL_ELECTIVES = listOf(
        CourseInfo("CMSC 143", "Graph Algorithms", 3.0, "Advanced graph algorithms and their applications in solving complex networks and pathfinding problems. Network flow, graph matching, vertex coloring, and shortest path algorithms in weighted networks are studied. Focus is placed on algorithmic efficiency and modeling real-world problems as graphs.", "CMSC 123", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 155", "Compiler Design and Construction", 3.0, "Theory and implementation of compilers and language translators. Components of a compiler, including lexical analyzers, parsers, semantic analyzers, and code generators, are designed and built. Knowledge of formal languages, data structures, and computer organization is integrated.", "CMSC 124, CMSC 141", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 170", "Introduction to Artificial Intelligence", 3.0, "Fundamental concepts, theories, and algorithms of artificial intelligence. Heuristic search techniques, knowledge representation, logical reasoning, and automated planning are covered. Intelligent agents capable of solving games, puzzles, and optimization problems are designed and implemented.", "CMSC 123", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 172", "Robot Modeling", 3.0, "Mathematical modeling and kinematics of robotic manipulators and mobile robots. Joint space representations, coordinate transformations, forward and inverse kinematics, and workspace analysis are studied. Software and mathematical foundations are provided to program robotic motion control systems.", "Math 120, CMSC 123", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 173", "Machine Learning", 3.0, "Algorithmic frameworks and statistical principles of machine learning. Supervised learning models like decision trees and neural networks, alongside unsupervised methods like clustering, are covered. Machine learning models are trained, evaluated, and deployed on diverse datasets.", "CMSC 176, Stat 121", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 175", "Information Technology Project Management", 3.0, "Concepts, tools, and methodologies required to manage complex software and information technology projects. Project scheduling, budgeting, risk management, quality assurance, and team leadership are studied. Industry-standard frameworks are applied to ensure successful project delivery.", "CMSC 128.1", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 180", "Parallel Computing", 3.0, "Parallel computer architectures, parallel programming models, and algorithms for distributed systems. Designing and writing parallel programs using Message Passing Interface (MPI) and OpenMP is mastered. Optimization techniques are emphasized to maximize processing speed and efficiency on multi-core systems.", "CMSC 125, CMSC 135", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 181", "IT Service Management", 3.0, "Frameworks, practices, and lifecycle stages of designing, delivering, and managing high-quality IT services. Industry-standard methodologies such as ITIL are studied to understand service strategy, design, transition, and operations. IT services are aligned with organizational goals and business needs.", "CMSC 128.1", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("CMSC 191", "Special Topics", 3.0, "In-depth study of a selected advanced topic of current interest in computer science. Subject matter varies each semester, covering cutting-edge fields such as bioinformatics, cloud computing, blockchain, or advanced cybersecurity. Students explore advanced research areas not covered in the core curriculum.", "Consent of Instructor", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("HI 193.2", "Genetic Algorithms and Genetic Programming", 3.0, "Evolutionary computation techniques modeled after biological natural selection and genetics. Genetic operators, selection methods, representation schemes, and fitness evaluations are studied to solve optimization problems. Evolutionary algorithms are implemented to search complex spaces and automatically generate programs.", "CMSC 123", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Stat 186", "Time Series Analysis", 3.0, "Statistical techniques for modeling and forecasting data that are collected sequentially over time. Autoregressive integrated moving average (ARIMA) models, seasonal decomposition, and smoothing techniques are studied. Software-based forecasting tools are integrated for applications in finance, economics, and environmental sciences.", "Stat 122", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Stat 187", "Applied Bayesian Inference", 3.0, "Practical applications of Bayesian statistics using computer-intensive sampling methods. Prior beliefs are formulated, hierarchical Bayesian models built, and data analyzed using modern computational tools. Decision-making under uncertainty is supported across biology, public health, and social sciences.", "Stat 122", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Stat Comp 181.1", "Linear Models in Statistical Computing I", 3.0, "Theory, estimation, and diagnostics of simple and multiple linear regression models. Matrix formulations of linear models, analysis of variance (ANOVA), and model selection techniques are studied. Statistical software is integrated to analyze real-world datasets and evaluate model assumptions.", "Stat 121", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Stat Comp 181.2", "Linear Models in Statistical Computing II", 3.0, "Continuation of Linear Models I, extending regression theory to generalized linear models (GLMs). Logistic regression, Poisson regression, and log-linear models are studied for categorical and non-normal data. Model diagnostics, deviance analysis, and implementation are emphasized using statistical programming environments.", "Stat Comp 181.1", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Stat Comp 185", "Stochastic Models", 3.0, "Probabilistic models that evolve over time, such as Markov chains, Poisson processes, and renewal systems. Queueing theory, random walks, and simulation techniques are studied for modeling random systems. Foundation is provided for analyzing networks, financial systems, and computer system performance.", "Stat 121", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 126", "Real Analysis", 3.0, "Rigorous theoretical foundations of calculus for real-valued functions. Properties of real numbers, metric spaces, limits, continuity, differentiability, and Riemann integration are covered. Construction of formal mathematical proofs and critical reasoning are emphasized.", "Math 85", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 162", "Theory of Interests", 3.0, "Mathematical theory of interest rates, annuities, amortizations, and financial transactions. Present and future value calculations, yield rates, and bond valuation methods are studied. Foundational mathematical models are provided for actuarial science, financial analysis, and investment management.", "Math 84", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 164", "Life Contingencies", 3.0, "Mathematical models used in actuarial science to calculate life insurance premiums and reserves. Survival distributions, life tables, life annuities, and net premiums are studied under various probability models. Essential foundation is provided for students specializing in actuarial fields.", "Math 162, Stat 121", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 165", "Finite Differences", 3.0, "Calculus of finite differences, difference equations, and numerical interpolation techniques. Operators, summation formulas, and methods of solving linear difference equations are studied. Useful skills are developed in numerical modeling, actuarial mathematics, and discrete-time system analysis.", "Math 84", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 180.1", "Operations Research I", 3.0, "Basic concepts and mathematical models of operations research for decision-making optimization. Linear programming, simplex algorithms, duality, sensitivity analysis, and transportation problems are covered. Formulation and computational methods are utilized to solve real-world resource allocation problems.", "Math 120", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 180.2", "Operations Research II", 3.0, "Continuation of Operations Research I, focusing on dynamic programming, integer programming, and network models. Inventory theory, deterministic and probabilistic queuing systems, and decision-making under uncertainty are studied. Complex models are constructed to optimize processes and systems in engineering and business.", "Math 180.1", 4, "Elective", "OTHER_MAJOR"),
        CourseInfo("Math 181", "Linear and Integer Programming", 3.0, "In-depth study of the mathematical theory and computational algorithms of linear and integer optimization. Interior-point methods, cutting-plane algorithms, branch-and-bound techniques, and network optimization are studied. Skills are provided to solve large-scale discrete and continuous optimization problems.", "Math 120", 4, "Elective", "OTHER_MAJOR")
    )

    val FULL_CURRICULUM = listOf(
        // First Year, 1st Semester
        CourseInfo("GE 1", "General Education Slot 1", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 1, "First Semester", "GE"),
        CourseInfo("GE 2", "General Education Slot 2", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 1, "First Semester", "GE"),
        CourseInfo("GE 3", "General Education Slot 3", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 1, "First Semester", "GE"),
        CourseInfo("Math 83", "Essentials of Analysis I", 5.0, "Fundamental concepts of differential and integral calculus for functions of a single variable. Coverage includes limits, continuity, derivatives, and their applications to optimization and curve sketching. Basic integration techniques and the fundamental theorem of calculus are also explored.", "HS Algebra & Trigonometry", 1, "First Semester", "OTHER_MAJOR"),
        CourseInfo("Math 101", "Elementary Statistics", 3.0, "Introduction to the basic principles of descriptive and inferential statistics. Methods of data collection, organization, presentation, and probability concepts are covered. Hypothesis testing, correlation, and regression analysis are utilized for basic decision-making.", "HS Algebra & Trigonometry", 1, "First Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 11", "Introduction to Computer Science", 3.0, "Basic concepts of computer systems, algorithmic problem solving, and structured programming. Logical and analytical skills are developed by writing, debugging, and executing programs in a high-level language. A solid entry point into the discipline of computer science is established.", "None", 1, "First Semester", "CMSC_MAJOR"),
        CourseInfo("PE 1", "Physical Education 1", 2.0, "Physical fitness, motor skill development, and the promotion of a healthy, active lifestyle. Active participation in physical activities, sports, or dance builds strength, endurance, and coordination. Teamwork, personal discipline, and the lifelong benefits of regular physical exercise are emphasized.", "None", 1, "First Semester", "PE"),
        CourseInfo("NSTP 1", "National Service Training Program 1", 3.0, "Civic consciousness and defense preparedness are developed in the youth by fostering service and patriotism. Active participation is directed toward community welfare, environmental protection, literacy training, or military science components. Socially responsible citizens are produced to contribute to national development and community progress.", "None", 1, "First Semester", "NSTP"),

        // First Year, 2nd Semester
        CourseInfo("GE 4", "General Education Slot 4", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 1, "Second Semester", "GE"),
        CourseInfo("Math 84", "Essentials of Analysis II", 5.0, "Continuation of Analysis I, focusing on advanced integration techniques and their applications to area, volume, and arc length. Infinite sequences and series are introduced, including tests for convergence and power series representations. Polar coordinates and parametric equations are also explored.", "Math 83", 1, "Second Semester", "OTHER_MAJOR"),
        CourseInfo("Physics 71", "Elementary Physics I", 4.0, "Principles of classical mechanics, heat, and thermodynamics are covered. Concepts such as kinematics, dynamics, work, energy, momentum, and rotational motion are explored. Problem-solving skills are developed through the application of physical laws to real-world scenarios.", "Math 83", 1, "Second Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 21", "Fundamentals of Programming", 3.0, "Systematic programming techniques and intermediate language features are covered in depth. Focus is directed toward memory management, pointers, recursion, and the implementation of basic file input and output operations. Writing efficient, modular, and well-documented code using structured programming paradigms is emphasized.", "CMSC 11", 1, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 55", "Discrete Mathematical Structures in Computer Science", 4.0, "Mathematical foundations of computer science, including propositional logic, set theory, relations, and functions. Methods of mathematical proof, mathematical induction, and combinatorics are covered. Graph theory, trees, and basic algebraic structures are discussed as tools for modeling computational problems.", "CMSC 11", 1, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("PE 2", "Physical Education 2", 2.0, "Physical fitness, motor skill development, and the promotion of a healthy, active lifestyle. Active participation in physical activities, sports, or dance builds strength, endurance, and coordination. Teamwork, personal discipline, and the lifelong benefits of regular physical exercise are emphasized.", "None", 1, "Second Semester", "PE"),
        CourseInfo("NSTP 2", "National Service Training Program 2", 3.0, "Civic consciousness and defense preparedness are developed in the youth by fostering service and patriotism. Active participation is directed toward community welfare, environmental protection, literacy training, or military science components. Socially responsible citizens are produced to contribute to national development and community progress.", "None", 1, "Second Semester", "NSTP"),

        // Second Year, 1st Semester
        CourseInfo("GE 5", "General Education Slot 5", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 2, "First Semester", "GE"),
        CourseInfo("Math 85", "Essentials of Analysis III", 3.0, "Calculus concepts are extended to functions of several variables, covering partial derivatives and multiple integrals. Vector calculus is studied, including line and surface integrals, Green's theorem, Stokes' theorem, and the divergence theorem. Foundation is prepared for advanced topics in physics, engineering, and scientific computing.", "Math 84", 2, "First Semester", "OTHER_MAJOR"),
        CourseInfo("Chem 32", "Chemistry of Biomolecules", 3.0, "Structures, properties, and biological functions of major classes of biomolecules such as proteins, carbohydrates, lipids, and nucleic acids. Chemical principles underlying cellular processes, enzyme catalysis, and metabolic pathways are studied. Interdisciplinary connections between chemistry and health-related informatics are highlighted.", "None", 2, "First Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 23", "Object-Oriented Programming Paradigms", 3.0, "Object-oriented paradigm focusing on classes, objects, inheritance, polymorphism, and encapsulation. Software systems are designed, implemented, and analyzed using modern object-oriented programming languages. Graphical user interface design and event-driven programming are also introduced.", "CMSC 21", 2, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 123", "Data Structures", 3.0, "Representation, implementation, and analysis of fundamental data structures. Arrays, linked lists, stacks, queues, trees, heaps, and graphs are implemented and analyzed. Selection and design of appropriate data structures to solve complex algorithmic problems efficiently is prioritized.", "CMSC 21, CMSC 55", 2, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 130", "Logic Design & Digital Computer Circuits", 3.0, "Fundamental concepts of digital logic, boolean algebra, and the design of combinational and sequential circuits. Components such as logic gates, multiplexers, decoders, flip-flops, registers, and counters are covered. Essential hardware foundation is provided to understand how computer processors are built.", "CMSC 55", 2, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 171", "Ethical & Social Issues in Computer Science", 1.0, "Social, ethical, and legal issues surrounding the use of computers and information technology. Intellectual property, privacy, security, and professional responsibility are discussed. Future computer scientists are encouraged to consider the societal impact of their technology and software products.", "None", 2, "First Semester", "CMSC_MAJOR"),
        CourseInfo("PE 3", "Physical Education 3", 2.0, "Physical fitness, motor skill development, and the promotion of a healthy, active lifestyle. Active participation in physical activities, sports, or dance builds strength, endurance, and coordination. Teamwork, personal discipline, and the lifelong benefits of regular physical exercise are emphasized.", "None", 2, "First Semester", "PE"),

        // Second Year, 2nd Semester
        CourseInfo("GE 6", "General Education Slot 6", 3.0, "Required General Education course slot. Must take one of the required GEs.", "None", 2, "Second Semester", "GE"),
        CourseInfo("Stat 121", "Applied Probability Models", 3.0, "Probability theory with an emphasis on its applications in computer science and data science. Random variables, probability distributions, expectation, joint distributions, and limit theorems are studied. Mathematical frameworks are provided to build and analyze probabilistic models of real-world phenomena.", "Math 101", 2, "Second Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 121", "Web Programming", 3.0, "Design and development of modern web-based applications. Client-side technologies like HTML, CSS, and JavaScript are learned alongside server-side technologies and databases. Web standards, security, and the implementation of interactive user experiences are emphasized.", "CMSC 23", 2, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 124", "Design & Implementation of Programming Languages", 3.0, "Design principles, syntax, semantics, and implementation mechanisms of programming languages. Different programming paradigms, including functional, logical, and imperative styles, are studied. Lexical analysis, parsing, and runtime environment characteristics of compiler and interpreter systems are covered.", "CMSC 23, CMSC 123", 2, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 127", "Database Systems", 3.0, "Concepts, models, and architectures of database management systems. Relational algebra, database design, normalization, and the Structured Query Language (SQL) are mastered for data definition and manipulation. Transaction management, database security, and modern non-relational database architectures are also touched upon.", "CMSC 23", 2, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 135", "Computer Organization & Architecture", 3.0, "Design, internal structure, and organization of modern computer systems. CPU components, instruction set architectures, assembly language, memory hierarchy, and input/output interfaces are studied. The gap between high-level software development and underlying hardware execution is bridged.", "CMSC 21, CMSC 130", 2, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("PE 4", "Physical Education 4", 2.0, "Physical fitness, motor skill development, and the promotion of a healthy, active lifestyle. Active participation in physical activities, sports, or dance builds strength, endurance, and coordination. Teamwork, personal discipline, and the lifelong benefits of regular physical exercise are emphasized.", "None", 2, "Second Semester", "PE"),

        // Second Year, Midyear
        CourseInfo("GE 7", "General Education Slot 7", 3.0, "General Education Elective slot. Choose from elective options.", "None", 2, "Midyear", "GE"),
        CourseInfo("GE 8", "General Education Slot 8", 3.0, "General Education Elective slot. Choose from elective options.", "None", 2, "Midyear", "GE"),

        // Third Year, 1st Semester
        CourseInfo("Stat 122", "Applied Bayesian Inferential Models", 3.0, "Bayesian statistical methods and their computational applications. Bayes' theorem, prior and posterior distributions, conjugate models, and Markov Chain Monte Carlo (MCMC) methods are explored. Skills are developed to perform robust probabilistic reasoning and model-based statistical inference.", "Stat 121", 3, "First Semester", "OTHER_MAJOR"),
        CourseInfo("Math 120", "Linear Algebra", 3.0, "Theory and applications of vector spaces, linear transformations, matrices, determinants, and systems of linear equations. Eigenvalues, eigenvectors, and inner product spaces are studied. Foundational mathematical tools are provided for computer graphics, machine learning, and data science.", "Math 85", 3, "First Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 125", "Operating Systems", 3.0, "Concepts, structure, and design of modern operating systems. Process management, CPU scheduling, inter-process communication, memory management, file systems, and security are covered. Practical insights are gained into how operating systems coordinate hardware resources and support user applications.", "CMSC 123", 3, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 122", "Human Computer Interaction", 3.0, "Principles of user-centered design, prototyping, and evaluation of interactive software systems. Human cognitive abilities, ergonomics, and social factors are studied for their influence on digital interface design. Creation of intuitive, accessible, and user-friendly software applications is emphasized.", "CMSC 121", 3, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 128.1", "Software Engineering I", 3.0, "Software development life cycle, focusing on requirement analysis, software design, and system architecture. Agile and traditional software engineering methodologies, version control systems, and testing practices are covered. Teams draft specifications and design models for a comprehensive software project.", "CMSC 121, CMSC 127", 3, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 176", "Fundamentals of Data Science", 3.0, "Core concepts, methodologies, and tools used in data science. The entire data science pipeline is covered, including data collection, cleaning, exploratory data analysis, and basic modeling. Statistical methods and programming languages are utilized to extract actionable insights from complex datasets.", "CMSC 127, Stat 121", 3, "First Semester", "CMSC_MAJOR"),
        
        // Track Specific Major Course 1
        CourseInfo("Stat 130", "Nonparametric Statistical Methods", 3.0, "Statistical methods that do not rely on standard assumptions about the underlying probability distributions of data. Rank-based tests, goodness-of-fit tests, measures of association, and bootstrap methods are studied. Practical analysis of data is performed where normal distribution assumptions cannot be met.", "Math 101", 3, "First Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Statistical Computing"),
        CourseInfo("HI 191", "Fundamentals of Health Informatics", 3.0, "Fundamental concepts of information technology as applied to clinical care, healthcare management, and public health. Electronic health records, clinical decision support systems, and telemedicine are explored. Critical roles of data standards, security, and ethics in medical informatics are emphasized.", "None", 3, "First Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Health Informatics"),

        // Third Year, 2nd Semester
        CourseInfo("Math 121.1", "Elementary Differential Equations I", 3.0, "Methods for solving first-order and linear higher-order ordinary differential equations. Applications of differential equations in modeling physical, biological, and engineering systems are studied. Laplace transforms, power series solutions, and qualitative analysis of systems are explored.", "Math 85", 3, "Second Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 128.2", "Software Engineering II", 3.0, "Continuation of Software Engineering I, focusing on the implementation, deployment, testing, and maintenance of software systems. Teams build, test, and deliver the software designed in the prerequisite course. Agile development, continuous integration, code quality, and project management are emphasized.", "CMSC 128.1", 3, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 138", "Computer Networking", 3.0, "Design, architecture, and protocols of computer communication networks. Physical layer transmission, data link protocols, routing algorithms, transport layer services, and application layer protocols like HTTP and DNS are covered. Network socket programming and configuration are explored to understand how the internet functions.", "CMSC 125", 3, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 161", "Interactive Computer Graphics", 3.0, "Fundamental mathematical and algorithmic concepts of 2D and 3D computer graphics. Rendering, transformation matrices, viewing pipelines, shading, texture mapping, and ray tracing are studied. Graphics libraries are utilized to design and implement interactive visual applications and simulations.", "CMSC 123, Math 120", 3, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 177", "Model Building and Assessment in Data Science", 3.0, "Building, validating, and optimizing predictive and explanatory models using data science workflows. Model selection techniques, cross-validation, hyperparameter tuning, and error analysis are studied. Skills are provided to assess model performance, interpret results, and avoid overfitting.", "CMSC 176, Stat 122", 3, "Second Semester", "CMSC_MAJOR"),
        
        // Track Specific Major Course 2
        CourseInfo("Stat Comp 181.1", "Linear Models in Statistical Computing I", 3.0, "Theory, estimation, and diagnostics of simple and multiple linear regression models. Matrix formulations of linear models, analysis of variance (ANOVA), and model selection techniques are studied. Statistical software is integrated to analyze real-world datasets and evaluate model assumptions.", "Stat 121", 3, "Second Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Statistical Computing"),
        CourseInfo("HI 193.1", "Representation and Algorithms for Computational Biochemistry", 3.0, "Computational models, algorithms, and data representations used to study biological macromolecules and chemical compounds. Molecular visualization, sequence alignment, protein folding algorithms, and molecular dynamics simulations are studied. A functional bridge is established between computer science, chemistry, and health informatics.", "HI 191", 3, "Second Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Health Informatics"),

        // Third Year, Midyear
        CourseInfo("CMSC 190", "Practicum", 3.0, "Supervised, real-world industry experience in an information technology or research organization. Theoretical knowledge is applied to solve practical computer science problems in a professional setting. Professional networking, teamwork, and the development of soft skills in the workplace are encouraged.", "Junior Standing", 3, "Midyear", "CMSC_MAJOR"),

        // Fourth Year, 1st Semester
        CourseInfo("CMSC 141", "Automata & Language Theory", 3.0, "Abstract mathematical models of computation, including finite automata, pushdown automata, and Turing machines. Formal grammars, regular expressions, and context-free languages are studied. Theoretical limits of what can be computed and the foundations of compiler design are explored.", "CMSC 124", 4, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 150", "Computer Security", 3.0, "Principles, mechanisms, and practices of securing computer systems and communication networks. Symmetric and asymmetric cryptography, access control, malware analysis, network security protocols, and secure software development are covered. Potential vulnerabilities are analyzed and defensive measures are implemented to protect digital assets.", "CMSC 121, CMSC 138", 4, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 178", "Algorithm Design and Software Foundation in Data Science", 3.0, "Advanced algorithm design integrated with the software engineering principles required for large-scale data science applications. Efficient data processing algorithms, parallel computation frameworks, and high-performance computing strategies are studied. Focus is directed toward developing robust software foundations capable of handling big data challenges.", "CMSC 123, CMSC 176", 4, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 197", "Undergraduate Seminar", 1.0, "Discussion of current research trends, emerging technologies, and professional topics in computer science. Academic papers are analyzed, presentations prepared, and peer reviews actively conducted. Focus is placed on developing communication skills, scientific literacy, and preparation for undergraduate research.", "Senior Standing", 4, "First Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 199", "Research Methods in Computer Science", 3.0, "Fundamentals of scientific research, including problem formulation, literature review, methodology design, and ethical considerations. Writing a formal research proposal and preparing scientific technical documentation are mastered. Groundwork is laid for the execution of a Capstone or special problem project.", "Senior Standing", 4, "First Semester", "CMSC_MAJOR"),
        
        // Track Specific Major Course 3
        CourseInfo("Stat Comp 183", "Multivariate Statistical Model", 3.0, "Multivariate statistical techniques used to analyze complex datasets with multiple dependent variables. Principal component analysis, factor analysis, cluster analysis, and multivariate regression models are studied. Practical applications utilize statistical software to identify underlying patterns in multidimensional data.", "Stat 122", 4, "First Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Statistical Computing"),
        CourseInfo("HI 192", "Knowledge Representation & Health Decision Support System", 3.0, "Methodologies used to represent clinical knowledge and build computer-based health decision support tools. Expert systems, rule-based reasoning, Bayesian networks, and clinical ontologies are studied. Systems are implemented to assist healthcare professionals in diagnosis, treatment planning, and error reduction.", "HI 191", 4, "First Semester", "OTHER_MAJOR", isTrackSpecific = true, requiredTrack = "Health Informatics"),
        
        // CMSC Elective 1 slot
        CourseInfo("CMSC Elective 1", "Computer Science Elective 1", 3.0, "Specialized Computer Science Elective. Choose from CS electives list.", "Varies", 4, "First Semester", "CMSC_MAJOR"),

        // Fourth Year, 2nd Semester
        CourseInfo("Math 174", "Numerical Analysis I", 3.0, "Numerical methods and algorithms for solving mathematical problems that cannot be solved analytically. Root-finding, numerical interpolation, approximation theory, numerical differentiation, and numerical integration are covered. Algorithms are implemented using programming languages to analyze stability and error bounds.", "CMSC 21, Math 121.1", 4, "Second Semester", "OTHER_MAJOR"),
        CourseInfo("CMSC 142", "Design & Analysis of Algorithms", 3.0, "Algorithmic design paradigms such as divide-and-conquer, greedy algorithms, dynamic programming, and backtracking. Methods for analyzing the time and space complexity of algorithms using asymptotic notations are mastered. Computational complexity classes, including P, NP, and NP-completeness, are also introduced.", "CMSC 123", 4, "Second Semester", "CMSC_MAJOR"),
        CourseInfo("CMSC 198", "Special Problem", 3.0, "Independent research or development project in computer science requiring design, implementation, and documentation. Cumulative knowledge is applied to solve a significant problem under the supervision of a faculty adviser. The project culminates in a written thesis and an oral defense before a panel of experts.", "CMSC 197, CMSC 199", 4, "Second Semester", "CMSC_MAJOR"),
        
        // CMSC Elective 2 slot
        CourseInfo("CMSC Elective 2", "Computer Science Elective 2", 3.0, "Specialized Computer Science Elective. Choose from CS electives list.", "Varies", 4, "Second Semester", "CMSC_MAJOR"),
        
        // PI 100
        CourseInfo("PI 100", "The Life and Works of Jose Rizal", 3.0, "Life, works, and writings of the Philippine national hero, Dr. Jose Rizal. Major novels, essays, and correspondence are read and analyzed within their 19th-century colonial context. Nationalism, civic duty, and critical thinking about Philippine society are fostered.", "None", 4, "Second Semester", "PI100")
    )

    private val trackCourseListCache = ConcurrentHashMap<String, List<CourseInfo>>()
    private val searchedCoursesCache = ConcurrentHashMap<String, List<CourseInfo>>()
    private val courseLookupByTrackCache = ConcurrentHashMap<String, Map<String, CourseInfo>>()

    fun getCourseListForTrack(track: String): List<CourseInfo> {
        return trackCourseListCache.getOrPut(track) {
            FULL_CURRICULUM.filter { !it.isTrackSpecific || it.requiredTrack == track }
        }
    }

    fun getAllSearchedCourses(track: String): List<CourseInfo> {
        return searchedCoursesCache.getOrPut(track) {
            val list = getCourseListForTrack(track).toMutableList()
            // Add required GEs with their actual codes
            list.addAll(REQUIRED_GES)
            // Add elective GEs with their actual codes
            list.addAll(ELECTIVE_GES)
            // Add elective CS subjects
            list.addAll(SPECIAL_ELECTIVES)
            list.filter {
                val isGeSlot = it.code.startsWith("GE ") && it.code.substringAfter("GE ").toIntOrNull() != null
                val isPeSlot = it.code.startsWith("PE ") && it.code.substringAfter("PE ").toIntOrNull() != null
                !isGeSlot && !isPeSlot
            }.distinctBy { it.code.uppercase().trim() }
        }
    }

    fun findCourseByCode(code: String, track: String): CourseInfo? {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty()) return null
        val lookup = courseLookupByTrackCache.getOrPut(track) {
            val map = HashMap<String, CourseInfo>()
            for (course in getAllSearchedCourses(track)) {
                map.putIfAbsent(course.code.trim().uppercase(), course)
            }
            for (course in getCourseListForTrack(track)) {
                map.putIfAbsent(course.code.trim().uppercase(), course)
            }
            map
        }
        return lookup[normalized]
    }

    val SPECIAL_ELECTIVE_CODES: Set<String> by lazy {
        SPECIAL_ELECTIVES.map { it.code.uppercase().trim() }.toSet()
    }

    val ALL_GE_CODES: Set<String> by lazy {
        (REQUIRED_GES + ELECTIVE_GES).map { it.code.uppercase().trim() }.toSet() + "NATSCI II"
    }

    private val postrequisitesMap: Map<String, List<String>> by lazy {
        val result = LinkedHashMap<String, MutableList<String>>()
        val allCourses = (FULL_CURRICULUM + SPECIAL_ELECTIVES).distinctBy { it.code.uppercase().trim() }
        val nonCoursePrereqs = setOf(
            "NONE", "VARIES", "HS ALGEBRA & TRIGONOMETRY",
            "JUNIOR STANDING", "SENIOR STANDING", "CONSENT OF INSTRUCTOR"
        )
        allCourses.forEach { course ->
            val prereqStr = course.prerequisites.trim()
            if (prereqStr.isEmpty()) return@forEach
            prereqStr.split(",").map { it.trim() }.forEach { prereq ->
                val normPrereq = prereq.uppercase()
                if (normPrereq.isNotEmpty() && normPrereq !in nonCoursePrereqs) {
                    val list = result.getOrPut(normPrereq) { mutableListOf() }
                    if (list.none { it.equals(course.code, ignoreCase = true) }) {
                        list.add(course.code)
                    }
                }
            }
        }
        result
    }

    fun getPostrequisites(courseCode: String): String {
        val normalized = courseCode.uppercase().trim()
        val list = postrequisitesMap[normalized]
        return if (list.isNullOrEmpty()) "None" else list.joinToString(", ")
    }
}
