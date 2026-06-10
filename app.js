let currentUser = null;

document.getElementById("loginForm").addEventListener("submit", login);
document.getElementById("signupForm").addEventListener("submit", signup);

function signup(event) {
  event.preventDefault();

  const name = document.getElementById("signupName").value.trim();
  const email = document.getElementById("signupEmail").value.trim();
  const password = document.getElementById("signupPassword").value.trim();
  const skill = document.getElementById("signupSkill").value.trim();
  const want = document.getElementById("signupWant").value.trim();

  if (!name || !email || !password || !skill || !want) {
    alert("Please fill in every signup field.");
    return;
  }

  fetch("/signup", {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded"
    },
    body: new URLSearchParams({
      name,
      email,
      password,
      skill,
      want
    })
  })
    .then(res => res.text())
    .then(data => {
      if (data === "exists") {
        alert("This email is already registered. Please log in.");
      } else if (data === "ok") {
        alert("Signup successful! Please log in with your new account.");
        document.getElementById("signupForm").reset();
      } else {
        alert("Failed to sign up. Try again later.");
      }
    })
    .catch(() => {
      alert("Unable to sign up right now.");
    });
}

function login(event) {
  event.preventDefault();

  const email = document.getElementById("loginEmail").value.trim();
  const password = document.getElementById("loginPassword").value.trim();

  if (!email || !password) {
    alert("Please enter both email and password.");
    return;
  }

  fetch("/login", {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded"
    },
    body: new URLSearchParams({
      email,
      password
    })
  })
    .then(res => res.text())
    .then(data => {
      if (data === "error") {
        alert("Login failed. Check your email and password.");
        return;
      }

      const [name, userEmail, skill, want] = data.split(",");
      currentUser = { name, email: userEmail, skill, want };
      showDashboard();
      renderProfile();
      document.getElementById("loginForm").reset();
      document.getElementById("output").innerHTML = "";
    })
    .catch(() => {
      alert("Unable to log in right now.");
    });
}

function showDashboard() {
  document.getElementById("authSection").style.display = "none";
  document.getElementById("dashboard").style.display = "block";
}

function showAuth() {
  document.getElementById("authSection").style.display = "block";
  document.getElementById("dashboard").style.display = "none";
}

function renderProfile() {
  if (!currentUser) return;
  document.getElementById("profile").textContent = `Welcome, ${currentUser.name}`;
  document.getElementById("currentSkills").textContent = `I can teach: ${currentUser.skill} · I want to learn: ${currentUser.want}`;
}

function findMatches() {
  if (!currentUser || !currentUser.email) {
    alert("Please log in to find matches.");
    return;
  }

  fetch(`/matches?email=${encodeURIComponent(currentUser.email)}`)
    .then(res => res.text())
    .then(data => {
      const output = document.getElementById("output");
      if (!data) {
        output.innerHTML = `<p>No matching students found yet. Try updating your skills or checking again later.</p>`;
        return;
      }

      const matches = data.split(";").filter(Boolean);
      if (matches.length === 0) {
        output.innerHTML = `<p>No matching students found yet.</p>`;
        return;
      }

      output.innerHTML = matches
        .map(match => {
          const [name, email, skill, want] = match.split(",");
          return `
            <div class="match-card">
              <h3>${name}</h3>
              <p><strong>Email:</strong> ${email}</p>
              <p><strong>Teaches:</strong> ${skill}</p>
              <p><strong>Wants:</strong> ${want}</p>
            </div>
          `;
        })
        .join("");
    })
    .catch(() => {
      alert("Unable to load matches right now.");
    });
}

function updateSkills() {
  const newSkill = document.getElementById("updateSkill").value.trim();
  const newWant = document.getElementById("updateWant").value.trim();

  if (!currentUser || !currentUser.email) {
    alert("Please login first.");
    return;
  }

  if (!newSkill || !newWant) {
    alert("Please enter both skills.");
    return;
  }

  fetch("/update", {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded"
    },
    body: new URLSearchParams({
      email: currentUser.email,
      skill: newSkill,
      want: newWant
    })
  })
    .then(res => res.text())
    .then(data => {
      if (data === "updated") {
        currentUser.skill = newSkill;
        currentUser.want = newWant;
        renderProfile();
        document.getElementById("updateSkill").value = "";
        document.getElementById("updateWant").value = "";
        alert("Skills updated successfully!");
      } else {
        alert("Failed to update skills.");
      }
    })
    .catch(() => {
      alert("Unable to update skills right now.");
    });
}

function logout() {
  currentUser = null;
  document.getElementById("output").innerHTML = "";
  document.getElementById("loginForm").reset();
  document.getElementById("signupForm").reset();
  showAuth();
}